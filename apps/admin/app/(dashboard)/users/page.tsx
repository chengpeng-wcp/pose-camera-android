import { prisma } from '@/lib/prisma'

export const dynamic = 'force-dynamic'

export default async function UsersPage() {
  const users = await prisma.user.findMany({
    orderBy: { createdAt: 'desc' },
    take: 200,
    include: {
      memberships: {
        where: { expiresAt: { gt: new Date() } },
        orderBy: { expiresAt: 'desc' },
        take: 1,
      },
    },
  })

  const premiumCount = users.filter((u) => u.memberships.length > 0).length

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <h2 className="text-2xl font-bold text-gray-900">用户管理</h2>
        <span className="text-sm text-gray-400">
          共 {users.length} 人 · 会员 {premiumCount} 人
        </span>
      </div>

      <div className="bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
        <table className="w-full text-sm">
          <thead className="bg-gray-50 border-b border-gray-100">
            <tr>
              {['手机号', '会员状态', '到期时间', '注册时间'].map((h) => (
                <th key={h} className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wide">
                  {h}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-50">
            {users.map((user) => {
              const membership = user.memberships[0]
              return (
                <tr key={user.id} className="hover:bg-gray-50 transition-colors">
                  <td className="px-4 py-3 font-medium text-gray-900">{user.phone}</td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex px-2 py-0.5 rounded text-xs font-medium ${
                        membership
                          ? 'bg-green-50 text-green-700 ring-1 ring-green-200'
                          : 'bg-gray-100 text-gray-500'
                      }`}
                    >
                      {membership ? '会员' : '普通'}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-gray-400 text-xs">
                    {membership ? membership.expiresAt.toLocaleDateString('zh-CN') : '—'}
                  </td>
                  <td className="px-4 py-3 text-gray-400 text-xs">
                    {user.createdAt.toLocaleDateString('zh-CN')}
                  </td>
                </tr>
              )
            })}
            {users.length === 0 && (
              <tr>
                <td colSpan={4} className="px-4 py-16 text-center text-gray-400 text-sm">
                  暂无用户数据
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  )
}
