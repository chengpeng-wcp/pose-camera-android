/**
 * 从 pose_duck_label_categories.xlsx 导入 Pose，并按 README 中的 OSS 规则拼 URL。
 * 使用前配置 DATABASE_URL，执行: pnpm db:seed
 *
 * 会清空 poses 表再写入（仅本地/可控环境使用）。
 */
import { PrismaClient } from "@prisma/client";
import crypto from "crypto";
import fs from "fs";
import path from "path";
import { fileURLToPath } from "url";
import XLSX from "xlsx";

const __dirname = path.dirname(fileURLToPath(import.meta.url));

const OSS_BASE = "https://pose-camera.oss-cn-hangzhou.aliyuncs.com";

/** 001–004：`thumbnail/{seq}_.png`；005 起：`thumbnail/{seq}-.png`。overlay 均为 `overlay/{seq}.jpg` */
function thumbnailFileName(seq) {
  const n = parseInt(seq, 10);
  if (!Number.isNaN(n) && n >= 1 && n <= 4) return `${seq}_.png`;
  return `${seq}-.png`;
}

function poseUrls(seqRaw) {
  const seq = normalizeSeq(seqRaw);
  return {
    thumbnailUrl: `${OSS_BASE}/thumbnail/${thumbnailFileName(seq)}`,
    overlayUrl: `${OSS_BASE}/overlay/${seq}.jpg`,
  };
}

function normalizeSeq(s) {
  const t = String(s ?? "").trim();
  if (/^\d+$/.test(t)) return t.padStart(3, "0");
  return t;
}

function collapseSpace(s) {
  return String(s ?? "")
    .replace(/\s+/g, " ")
    .trim();
}

/** @param {string} s @param {number} max */
function trunc(s, max) {
  const t = collapseSpace(s);
  return t.length <= max ? t : t.slice(0, max);
}

function levelFromChinese(v) {
  const t = collapseSpace(v);
  if (t === "高级") return { level: "PREMIUM", isPremium: true };
  if (t === "基础") return { level: "BASIC", isPremium: false };
  throw new Error(`未知等级: ${JSON.stringify(v)}`);
}

function rowToPose(row, sortOrder) {
  const seq = normalizeSeq(row[0]);
  if (!seq) return null;

  const urls = poseUrls(seq);
  const category = trunc(row[3], 50);
  if (!category) throw new Error(`序号 ${seq} 缺少热门场景`);

  const subRaw = row[4];
  const subcategory = collapseSpace(subRaw) ? trunc(subRaw, 50) : null;

  // tags：拍摄景别、第二列「构图」、多人拍摄（气质已在 subcategory）
  const tagCandidates = [row[5], row[6], row[7]].map((c) => collapseSpace(c));
  const seen = new Set();
  const tags = [];
  for (const t of tagCandidates) {
    if (!t || seen.has(t)) continue;
    seen.add(t);
    tags.push(t);
  }

  const { level, isPremium } = levelFromChinese(row[2]);

  return {
    id: crypto.randomUUID(),
    category,
    subcategory,
    level,
    thumbnailUrl: urls.thumbnailUrl,
    overlayUrl: urls.overlayUrl,
    tags,
    sortOrder,
    isPremium,
  };
}

async function main() {
  const xlsxPath = path.join(
    __dirname,
    "..",
    "docs",
    "ui-screenshots",
    "pose-image-example",
    "pose_duck_label_categories.xlsx",
  );
  if (!fs.existsSync(xlsxPath)) {
    console.error("找不到 Excel:", xlsxPath);
    process.exit(1);
  }

  const wb = XLSX.readFile(xlsxPath);
  const sheet = wb.Sheets[wb.SheetNames[0]];
  const matrix = XLSX.utils.sheet_to_json(sheet, {
    header: 1,
    raw: false,
    defval: "",
  });

  const dataRows = matrix.slice(1).filter((r) => r && r.length);
  const poses = [];
  let order = 0;
  for (const row of dataRows) {
    const padded = [...row];
    while (padded.length < 8) padded.push("");
    const p = rowToPose(padded, order);
    if (p) {
      poses.push(p);
      order += 1;
    }
  }

  console.log("解析行数:", poses.length);
  console.log("示例第 1 条:", JSON.stringify(poses[0], null, 2));

  const prisma = new PrismaClient();
  try {
    await prisma.$transaction(async (tx) => {
      const deleted = await tx.pose.deleteMany({});
      console.log("已删除 poses 行数:", deleted.count);
      await tx.pose.createMany({ data: poses });
    });
    console.log("写入完成:", poses.length);
  } finally {
    await prisma.$disconnect();
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
