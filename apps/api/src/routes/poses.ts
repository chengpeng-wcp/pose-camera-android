import { FastifyPluginAsync } from 'fastify'
import { Level } from '@prisma/client'

interface PosesQuery {
  category?: string
  level?: Level
  page?: number
  pageSize?: number
}

interface UpdatesQuery {
  since?: string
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
      const cached = await server.redis.get(cacheKey)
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
      await server.redis.setex(cacheKey, 300, JSON.stringify(result))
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
      const cached = await server.redis.get('categories')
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

      await server.redis.setex('categories', 600, JSON.stringify(result))
      return result
    },
  })
}
