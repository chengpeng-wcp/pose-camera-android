import { NextRequest, NextResponse } from 'next/server'
import { prisma } from '@/lib/prisma'
import { Level } from '@prisma/client'

export async function GET(request: NextRequest) {
  const { searchParams } = new URL(request.url)
  const category = searchParams.get('category') ?? undefined
  const levelParam = searchParams.get('level')
  const level = levelParam === 'BASIC' || levelParam === 'PREMIUM' ? (levelParam as Level) : undefined

  const poses = await prisma.pose.findMany({
    where: {
      ...(category ? { category } : {}),
      ...(level ? { level } : {}),
    },
    orderBy: [{ category: 'asc' }, { sortOrder: 'asc' }],
  })

  return NextResponse.json(poses)
}

export async function POST(request: NextRequest) {
  const body = await request.json()
  const pose = await prisma.pose.create({ data: body })
  return NextResponse.json(pose, { status: 201 })
}
