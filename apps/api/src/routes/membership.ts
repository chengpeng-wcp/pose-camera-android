import { FastifyPluginAsync, FastifyRequest, FastifyReply } from 'fastify'

interface JwtPayload {
  userId: string
}

interface SubscribeBody {
  plan: 'monthly' | 'yearly'
  paymentToken?: string
}

const authenticate = async (request: FastifyRequest, reply: FastifyReply) => {
  try {
    await request.jwtVerify()
  } catch {
    reply.code(401).send({ error: '未授权，请先登录' })
  }
}

export const membershipRoutes: FastifyPluginAsync = async (server) => {
  server.get('/status', {
    preHandler: authenticate,
    handler: async (request) => {
      const { userId } = request.user as JwtPayload

      const membership = await server.prisma.membership.findFirst({
        where: { userId, expiresAt: { gt: new Date() } },
        orderBy: { expiresAt: 'desc' },
      })

      return {
        isPremium: !!membership,
        expiresAt: membership?.expiresAt ?? null,
      }
    },
  })

  server.post<{ Body: SubscribeBody }>('/subscribe', {
    preHandler: authenticate,
    schema: {
      body: {
        type: 'object',
        required: ['plan'],
        properties: {
          plan: { type: 'string', enum: ['monthly', 'yearly'] },
          paymentToken: { type: 'string' },
        },
      },
    },
    handler: async (request, reply) => {
      const { userId } = request.user as JwtPayload
      const { plan } = request.body

      // TODO: 验证 paymentToken（微信支付 / 支付宝）

      const months = plan === 'yearly' ? 12 : 1
      const expiresAt = new Date()
      expiresAt.setMonth(expiresAt.getMonth() + months)

      const membership = await server.prisma.membership.create({
        data: { userId, expiresAt },
      })

      return reply.code(201).send({ expiresAt: membership.expiresAt })
    },
  })
}
