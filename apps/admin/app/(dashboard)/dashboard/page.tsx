import { prisma } from '@/lib/prisma'

export const dynamic = 'force-dynamic'

export default async function DashboardPage() {
  const [totalPoses, premiumPoses, totalUsers, activeMemberships] = await Promise.all([
    prisma.pose.count(),
    prisma.pose.count({ where: { level: 'PREMIUM' } }),
    prisma.user.count(),
    prisma.membership.count({ where: { expiresAt: { gt: new Date() } } }),
  ])

  const conversionRate =
    totalUsers > 0 ? ((activeMemberships / totalUsers) * 100).toFixed(1) : '0.0'

  const stats = [
    { label: 'Pose 总数', value: totalPoses, sub: `高级 ${premiumPoses} 个` },
    { label: '注册用户', value: totalUsers, sub: '累计' },
    { label: '有效会员', value: activeMemberships, sub: `转化率 ${conversionRate}%` },
  ]

  return (
    <div>
      <h2 className="text-2xl font-bold text-gray-900 mb-6">数据看板</h2>
      <div className="grid grid-cols-3 gap-6">
        {stats.map((stat) => (
          <div key={stat.label} className="bg-white rounded-xl border border-gray-100 shadow-sm p-6">
            <p className="text-sm text-gray-500">{stat.label}</p>
            <p className="text-4xl font-bold text-gray-900 mt-2 mb-1">{stat.value}</p>
            <p className="text-xs text-gray-400">{stat.sub}</p>
          </div>
        ))}
      </div>
    </div>
  )
}
