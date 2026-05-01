import { prisma } from '@/lib/prisma'

export const dynamic = 'force-dynamic'

export default async function PosesPage() {
  const poses = await prisma.pose.findMany({
    orderBy: [{ category: 'asc' }, { sortOrder: 'asc' }],
    take: 200,
  })

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <h2 className="text-2xl font-bold text-gray-900">Pose 管理</h2>
        <span className="text-sm text-gray-400">共 {poses.length} 个</span>
      </div>

      <div className="bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
        <table className="w-full text-sm">
          <thead className="bg-gray-50 border-b border-gray-100">
            <tr>
              {['分类', '子分类', '等级', '标签', '排序', '更新时间'].map((h) => (
                <th key={h} className="px-4 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wide">
                  {h}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-50">
            {poses.map((pose) => (
              <tr key={pose.id} className="hover:bg-gray-50 transition-colors">
                <td className="px-4 py-3 font-medium text-gray-900">{pose.category}</td>
                <td className="px-4 py-3 text-gray-500">{pose.subcategory ?? '—'}</td>
                <td className="px-4 py-3">
                  <span
                    className={`inline-flex px-2 py-0.5 rounded text-xs font-medium ${
                      pose.level === 'PREMIUM'
                        ? 'bg-amber-50 text-amber-700 ring-1 ring-amber-200'
                        : 'bg-gray-100 text-gray-600'
                    }`}
                  >
                    {pose.level === 'PREMIUM' ? '高级' : '基础'}
                  </span>
                </td>
                <td className="px-4 py-3 text-gray-400 text-xs">
                  {pose.tags.length > 0 ? pose.tags.join('、') : '—'}
                </td>
                <td className="px-4 py-3 text-gray-400">{pose.sortOrder}</td>
                <td className="px-4 py-3 text-gray-400 text-xs">
                  {pose.updatedAt.toLocaleDateString('zh-CN')}
                </td>
              </tr>
            ))}
            {poses.length === 0 && (
              <tr>
                <td colSpan={6} className="px-4 py-16 text-center text-gray-400 text-sm">
                  暂无 Pose 数据，请通过 API 导入
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  )
}
