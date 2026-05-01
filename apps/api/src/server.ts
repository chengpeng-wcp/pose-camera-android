import Fastify from 'fastify'
import cors from '@fastify/cors'
import jwt from '@fastify/jwt'
import { prismaPlugin } from './plugins/prisma'
import { redisPlugin } from './plugins/redis'
import { posesRoutes } from './routes/poses'
import { authRoutes } from './routes/auth'
import { membershipRoutes } from './routes/membership'

const server = Fastify({
  logger: {
    transport:
      process.env.NODE_ENV === 'development'
        ? { target: 'pino-pretty' }
        : undefined,
  },
})

async function start() {
  await server.register(cors, { origin: true })
  await server.register(jwt, {
    secret: process.env.JWT_SECRET ?? 'dev-secret-change-in-production',
  })

  await server.register(prismaPlugin)
  await server.register(redisPlugin)

  await server.register(authRoutes, { prefix: '/api/v1/auth' })
  await server.register(posesRoutes, { prefix: '/api/v1' })
  await server.register(membershipRoutes, { prefix: '/api/v1/membership' })

  server.get('/health', async () => ({ status: 'ok', timestamp: new Date().toISOString() }))

  const port = Number(process.env.PORT ?? 3001)
  await server.listen({ port, host: '0.0.0.0' })
}

start().catch((err) => {
  console.error(err)
  process.exit(1)
})
