#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
学习资源采集与SQL生成脚本

功能：
1) 合并内置优质资源 + 可选远程抓取资源（JSON接口）
2) URL 去重、标题去重
3) 自动生成 resource 与 resource_skill_rel 的 SQL

用法：
  python crawler/crawl_resources.py
  python crawler/crawl_resources.py --output generated_resources.sql --start-id 1001
"""

from __future__ import annotations

import argparse
import json
from dataclasses import dataclass, field
from datetime import date
from typing import Dict, Iterable, List, Set

import requests


HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
        "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
    )
}


@dataclass
class ResourceItem:
    name: str
    type: str
    desc: str
    url: str
    cover: str = ""
    skill_tags: List[str] = field(default_factory=list)


CURATED_RESOURCES: List[ResourceItem] = [
    ResourceItem("算法题精讲与LeetCode进阶", "视频课程", "覆盖双指针、二分、图论、DP等核心题型", "https://www.bilibili.com/video/BV13g41157hK", "", ["算法", "数据结构"]),
    ResourceItem("Java并发编程实战", "视频课程", "线程池、锁、JUC、并发容器完整实战", "https://www.bilibili.com/video/BV1Kb411W75N", "", ["Java", "后端开发"]),
    ResourceItem("Spring Boot 项目实战", "项目实战", "从0到1搭建企业后端，含鉴权与部署", "https://www.bilibili.com/video/BV1Es4y1q7Bf", "", ["Spring Boot", "Java", "后端开发"]),
    ResourceItem("MySQL索引与慢查询优化", "文章教程", "面向面试和生产优化的SQL调优笔记", "https://juejin.cn/post/6844904045708623880", "", ["MySQL", "数据库"]),
    ResourceItem("Redis缓存设计实战", "视频课程", "缓存穿透/击穿/雪崩与一致性实践", "https://www.bilibili.com/video/BV1cr4y1671t", "", ["Redis", "后端开发", "数据库"]),
    ResourceItem("Vue3 + Pinia 实战教程", "视频课程", "组件通信、状态管理、工程化规范", "https://www.bilibili.com/video/BV1Za4y1r7KE", "", ["Vue.js", "前端开发", "JavaScript"]),
    ResourceItem("React18 Hooks与工程化", "视频课程", "React18、Hooks、Router、状态管理", "https://www.bilibili.com/video/BV1wy4y1D7JT", "", ["React", "前端开发", "JavaScript"]),
    ResourceItem("Python数据分析入门", "视频课程", "Pandas、NumPy、可视化基础", "https://www.bilibili.com/video/BV1Bh411Q7Xk", "", ["Python", "数据分析"]),
    ResourceItem("机器学习实战路线", "视频课程", "监督学习/模型评估/项目实践", "https://www.bilibili.com/video/BV1Pa4y187Qo", "", ["机器学习", "Python"]),
    ResourceItem("计算机网络高频面试题", "文章教程", "TCP/HTTP/HTTPS等面试重点", "https://juejin.cn/post/6844904125793763336", "", ["计算机网络", "网络安全"]),
    ResourceItem("Docker容器化部署指南", "视频课程", "Dockerfile、Compose、镜像优化", "https://www.bilibili.com/video/BV11L411g7U1", "", ["Docker", "运维"]),
    ResourceItem("沟通表达与复盘能力提升", "文章教程", "结构化表达与复盘方法论", "https://juejin.cn/post/6866914148590592014", "", ["沟通能力", "职业发展"]),
]


REMOTE_FEEDS = [
    # 可替换为你自己的公开JSON源（字段需包含 title/url）
    "https://raw.githubusercontent.com/521xueweihan/HelloGitHub/master/data/month.json",
]


def fetch_remote_resources() -> List[ResourceItem]:
    items: List[ResourceItem] = []
    for feed in REMOTE_FEEDS:
        try:
            resp = requests.get(feed, headers=HEADERS, timeout=8)
            resp.raise_for_status()
            payload = resp.json()
            if isinstance(payload, dict):
                for v in payload.values():
                    if isinstance(v, list):
                        for row in v[:8]:
                            title = str(row.get("name") or row.get("title") or "").strip()
                            url = str(row.get("url") or row.get("link") or "").strip()
                            if title and url:
                                items.append(ResourceItem(title, "文章教程", "自动采集资源", url, "", ["职业发展"]))
            elif isinstance(payload, list):
                for row in payload[:12]:
                    title = str(row.get("name") or row.get("title") or "").strip()
                    url = str(row.get("url") or row.get("link") or "").strip()
                    if title and url:
                        items.append(ResourceItem(title, "文章教程", "自动采集资源", url, "", ["职业发展"]))
        except Exception:
            # 远程源不可达时直接跳过，保证脚本可用
            continue
    return items


def dedupe(resources: Iterable[ResourceItem]) -> List[ResourceItem]:
    seen_url: Set[str] = set()
    seen_name: Set[str] = set()
    result: List[ResourceItem] = []
    for r in resources:
        key_url = r.url.strip().lower()
        key_name = r.name.strip().lower()
        if not key_url or key_url in seen_url or key_name in seen_name:
            continue
        seen_url.add(key_url)
        seen_name.add(key_name)
        result.append(r)
    return result


def esc(text: str) -> str:
    return (text or "").replace("\\", "\\\\").replace("'", "''")


def build_sql(resources: List[ResourceItem], start_id: int = 1001) -> str:
    today = date.today().isoformat()
    lines: List[str] = ["SET NAMES utf8mb4;", ""]

    rid = start_id
    rel_lines: List[str] = []
    for r in resources:
        lines.append(
            "INSERT INTO resource (id,resource_name,resource_type,description,cover_url,resource_url,upload_user_id,status,validity_start,validity_end) "
            f"VALUES ({rid},'{esc(r.name)}','{esc(r.type)}','{esc(r.desc)}','{esc(r.cover)}','{esc(r.url)}',1,1,'{today}','2030-12-31');"
        )
        for skill in r.skill_tags:
            rel_lines.append(
                "INSERT INTO resource_skill_rel(resource_id, skill_id) "
                f"SELECT {rid}, id FROM skills WHERE skill_name = '{esc(skill)}' LIMIT 1;"
            )
        rid += 1

    lines.append("")
    lines.append("-- 资源-技能关联")
    lines.extend(rel_lines)
    lines.append("")
    lines.append(f"SELECT 'generated resources: {len(resources)}' AS status;")
    return "\n".join(lines)


def main() -> None:
    parser = argparse.ArgumentParser(description="学习资源采集与SQL生成")
    parser.add_argument("--output", default="generated_resources.sql", help="输出SQL文件名")
    parser.add_argument("--start-id", type=int, default=1001, help="resource起始ID")
    parser.add_argument("--dump-json", default="generated_resources.json", help="输出资源JSON文件")
    args = parser.parse_args()

    remote = fetch_remote_resources()
    merged = dedupe([*CURATED_RESOURCES, *remote])

    with open(args.dump_json, "w", encoding="utf-8") as f:
        json.dump([r.__dict__ for r in merged], f, ensure_ascii=False, indent=2)

    sql = build_sql(merged, args.start_id)
    with open(args.output, "w", encoding="utf-8") as f:
        f.write(sql)

    print(f"[OK] 资源总数: {len(merged)}")
    print(f"[OK] SQL文件: {args.output}")
    print(f"[OK] JSON文件: {args.dump_json}")


if __name__ == "__main__":
    main()
