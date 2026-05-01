import { FastifyPluginAsync } from 'fastify'

interface AuthBody {
  phone: string
}

export const authRoutes: FastifyPluginAsync = async (server) => {
  server.post<{ Body: AuthBody }>('/register', {
    schema: {
      body: {
        type: 'object',
        required: ['phone'],
        properties: {
          phone: { type: 'string', pattern: '^1[3-9]\\d{9}$' },
        },
      },
    },
    handler: async (request, reply) => {
      const { phone } = request.body

      const existing = await server.prisma.user.findUnique({ where: { phone } })
      if (existing) {
        return reply.code(409).send({ error: '手机号已注册' })
      }

      const user = await server.prisma.user.create({ data: { phone } })
      const token = server.jwt.sign({ userId: user.id }, { expiresIn: '30d' })

      return reply.code(201).send({ token, userId: user.id })
    },
  })

  server.post<{ Body: AuthBody }>('/login', {
    schema: {
      body: {
        type: 'object',
        required: ['phone'],
        properties: {
          phone: { type: 'string' },
        },
      },
    },
    handler: async (request, reply) => {
      const { phone } = request.body

      const user = await server.prisma.user.findUnique({ where: { phone } })
      if (!user) {
        return reply.code(404).send({ error: '用户不存在' })
      }

      const token = server.jwt.sign({ userId: user.id }, { expiresIn: '30d' })
      return { token, userId: user.id }
    },
  })
}
