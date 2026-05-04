import { FastifyPluginAsync } from 'fastify'
import { Level, Prisma, type Pose } from '@prisma/client'

interface PosesQuery {
  category?: string
  level?: Level
  page?: number
  pageSize?: number
}

type LibraryTab = 'scene' | 'style' | 'shot' | 'people'

const LIBRARY_TABS: { id: LibraryTab; label: string }[] = [
  { id: 'scene', label: '热门场景' },
  { id: 'style', label: '风格气质' },
  { id: 'shot', label: '拍摄景别' },
  { id: 'people', label: '拍摄人数' },
]

function sortZh(a: string, b: string) {
  return a.localeCompare(b, 'zh-Hans-CN')
}

function buildFacetOptions(poses: Pick<Pose, 'category' | 'subcategory' | 'tags'>[]) {
  const scene = new Set<string>()
  const style = new Set<string>()
  const shot = new Set<string>()
  const people = new Set<string>()
  for (const p of poses) {
    if (p.category) scene.add(p.category)
    if (p.subcategory) style.add(p.subcategory)
    if (p.tags[0]) shot.add(p.tags[0])
    if (p.tags[2]) people.add(p.tags[2])
  }
  return {
    scene: [...scene].sort(sortZh),
    style: [...style].sort(sortZh),
    shot: [...shot].sort(sortZh),
    people: [...people].sort(sortZh),
  }
}

const LIBRARY_POSE_TAKE = 500

interface UpdatesQuery {
  since?: string
}

async function redisGet(server: { redis: { get: (k: string) => Promise<string | null> }; log: { warn: (o: object) => void } }, key: string) {
  try {
    return await server.redis.get(key)
  } catch (e) {
    server.log.warn({ err: e, key, message: 'redis get failed' })
    return null
  }
}

async function redisSetex(
  server: { redis: { setex: (k: string, ttl: number, v: string) => Promise<unknown> }; log: { warn: (o: object) => void } },
  key: string,
  ttl: number,
  value: string,
) {
  try {
    await server.redis.setex(key, ttl, value)
  } catch (e) {
    server.log.warn({ err: e, key, message: 'redis setex failed' })
  }
}

export const posesRoutes: FastifyPluginAsync = async (server) => {
  server.get<{ Querystring: PosesQuery }>('/poses', {
    schema: {
      querystring: {
        type: 'object',
        properties: {
          category: { type: 'string' },
          level: { type: 'string', enum: ['BASIC', 'PREMIUM'] },
          page: { type: 'integer', minimum: 1, default: 1 },
          pageSize: { type: 'integer', minimum: 1, maximum: 100, default: 20 },
        },
      },
    },
    handler: async (request) => {
      const { category, level, page = 1, pageSize = 20 } = request.query
      const skip = (page - 1) * pageSize

      const where = {
        ...(category ? { category } : {}),
        ...(level ? { level } : {}),
      }

      const cacheKey = `poses:${JSON.stringify({ category, level, page, pageSize })}`
      const cached = await redisGet(server, cacheKey)
      if (cached) return JSON.parse(cached)

      const [poses, total] = await server.prisma.$transaction([
        server.prisma.pose.findMany({
          where,
          skip,
          take: pageSize,
          orderBy: [{ sortOrder: 'asc' }, { createdAt: 'desc' }],
        }),
        server.prisma.pose.count({ where }),
      ])

      const result = { data: poses, total, page, pageSize }
      await redisSetex(server, cacheKey, 300, JSON.stringify(result))
      return result
    },
  })

  server.get<{ Querystring: UpdatesQuery }>('/poses/updates', {
    schema: {
      querystring: {
        type: 'object',
        properties: {
          since: { type: 'string' },
        },
      },
    },
    handler: async (request) => {
      const { since } = request.query
      const sinceDate = since ? new Date(since) : new Date(0)

      const poses = await server.prisma.pose.findMany({
        where: { updatedAt: { gt: sinceDate } },
        orderBy: { updatedAt: 'asc' },
      })

      return { data: poses, syncedAt: new Date().toISOString() }
    },
  })

  server.get('/categories', {
    handler: async () => {
      const cached = await redisGet(server, 'categories')
      if (cached) return JSON.parse(cached)

      const categories = await server.prisma.pose.groupBy({
        by: ['category'],
        _count: { id: true },
        orderBy: { category: 'asc' },
      })

      const result = categories.map((c) => ({
        name: c.category,
        count: c._count.id,
      }))

      await redisSetex(server, 'categories', 600, JSON.stringify(result))
      return result
    },
  })

  server.get('/pose-library/facets', {
    handler: async () => {
      const cacheKey = 'pose-library:facets'
      const cached = await redisGet(server, cacheKey)
      if (cached) return JSON.parse(cached)

      const poses = await server.prisma.pose.findMany({
        select: { category: true, subcategory: true, tags: true },
      })
      const facetOptions = buildFacetOptions(poses)
      const result = {
        tabs: LIBRARY_TABS,
        facetOptions,
      }
      await redisSetex(server, cacheKey, 600, JSON.stringify(result))
      return result
    },
  })

  server.get<{ Querystring: { tab?: LibraryTab; value?: string } }>(
    '/pose-library/poses',
    {
      schema: {
        querystring: {
          type: 'object',
          required: ['tab', 'value'],
          properties: {
            tab: { type: 'string', enum: ['scene', 'style', 'shot', 'people'] },
            value: { type: 'string', minLength: 1 },
          },
        },
      },
      handler: async (request) => {
        const tab = request.query.tab!
        const value = request.query.value!
        const orderBy = [{ sortOrder: 'asc' as const }, { createdAt: 'desc' as const }]
        const take = LIBRARY_POSE_TAKE

        let data: Pose[]
        switch (tab) {
          case 'scene':
            data = await server.prisma.pose.findMany({
              where: { category: value },
              orderBy,
              take,
            })
            break
          case 'style':
            data = await server.prisma.pose.findMany({
              where: { subcategory: value },
              orderBy,
              take,
            })
            break
          case 'shot':
            data = await server.prisma.$queryRaw<Pose[]>(Prisma.sql`
              SELECT * FROM "poses"
              WHERE cardinality("tags") >= 1 AND "tags"[1] = ${value}
              ORDER BY "sortOrder" ASC, "createdAt" DESC
              LIMIT ${Prisma.raw(String(take))}
            `)
            break
          case 'people':
            data = await server.prisma.$queryRaw<Pose[]>(Prisma.sql`
              SELECT * FROM "poses"
              WHERE cardinality("tags") >= 3 AND "tags"[3] = ${value}
              ORDER BY "sortOrder" ASC, "createdAt" DESC
              LIMIT ${Prisma.raw(String(take))}
            `)
            break
          default:
            data = []
        }
        return { data }
      },
    },
  )
}
