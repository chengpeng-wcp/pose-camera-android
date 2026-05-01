import fp from 'fastify-plugin'
import { FastifyInstance } from 'fastify'
import fastifyRedis from '@fastify/redis'

export const redisPlugin = fp(async function (server: FastifyInstance) {
  await server.register(fastifyRedis, {
    url: process.env.REDIS_URL ?? 'redis://localhost:6379',
  })
})
