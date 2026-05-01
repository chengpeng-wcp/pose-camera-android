import type { Metadata } from 'next'
import './globals.css'

export const metadata: Metadata = {
  title: 'Pose拍鸭 管理后台',
  description: 'Pose拍鸭内容管理系统',
}

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="zh">
      <body className="bg-gray-100 text-gray-900">{children}</body>
    </html>
  )
}
