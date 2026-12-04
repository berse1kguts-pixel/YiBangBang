#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""给金蝶商品 MES_TEST_COAT001 上传图片并挂到商品 images 字段
接口:
  POST /jdy/v2/bd/material_picture
     body: {file_name, base_string: data:image/jpeg;base64,..., save_temp: 'false'}
     -> 返回 url; save_temp='false' 才走正式存储 /jdyattachmentimage/...,
        否则是临时文件 /ierp/tempfile/...(缺 id, 挂到商品后 404)
  POST /jdy/v2/bd/material  body: {id, number, name, base_unit_id, images:[url...]}
"""
import base64
import glob
import json
import mimetypes
import os
import sys
import time

from kd_api import KdClient

PRODUCT_ID = '2619791273606890497'
PRODUCT_NUMBER = 'MES_TEST_COAT001'
IMG_DIR = 'D:/program/code/YiBangBang/generated-images/compressed'

kd = KdClient()


def post_with_retry(path, body, retries=3):
    last = None
    for i in range(retries):
        try:
            return kd.post(path, body)
        except Exception as e:
            last = e
            time.sleep(1 + i)
    return -1, f'网络异常(重试{retries}次): {last}'


def upload_image(path):
    with open(path, 'rb') as f:
        data = f.read()
    mime = mimetypes.guess_type(path)[0] or 'image/jpeg'
    b64 = f'data:{mime};base64,' + base64.b64encode(data).decode()
    body = {
        'file_name': os.path.basename(path),
        'base_string': b64,
        'save_temp': 'false',  # 关键: 转正式存储, 否则返回临时文件 url 会 404
    }
    st, r = post_with_retry('/jdy/v2/bd/material_picture', body)
    if isinstance(r, str):
        raise RuntimeError(f'上传失败 HTTP {st}: {r[:200]}')
    if r.get('errcode') not in (0, None):
        raise RuntimeError(f"上传失败: {r.get('description')}")
    url = r['data']['url']
    if '/jdyattachmentimage/' not in url:
        raise RuntimeError(f'未拿到正式存储 url: {url[:200]}')
    return url


if __name__ == '__main__':
    if len(sys.argv) > 1:
        files = sys.argv[1:]
    else:
        files = sorted(glob.glob(os.path.join(IMG_DIR, '*.jpg')))
    if not files:
        print('没有找到图片')
        sys.exit(1)
    print('待上传', len(files), '张图片')

    # 1. 逐张上传拿正式 url
    urls = []
    for f in files:
        print('上传:', os.path.basename(f))
        url = upload_image(f)
        print('  ->', url[:130])
        urls.append(url)

    # 2. 挂到商品 images 字段
    st, r = kd.get('/jdy/v2/bd/material_detail', {'id': PRODUCT_ID})
    d = r.get('data', r)
    print('\n商品原图片数:', len(d.get('images') or []))
    save_body = {
        'id': PRODUCT_ID,
        'number': PRODUCT_NUMBER,
        'name': d.get('name'),
        'base_unit_id': d.get('base_unit_id'),
        'images': urls,
    }
    st, r = post_with_retry('/jdy/v2/bd/material', save_body)
    print('挂图保存: HTTP', st, json.dumps(r, ensure_ascii=False)[:200])

    # 3. 回读 + 验证 url 可访问
    st, r = kd.get('/jdy/v2/bd/material_detail', {'id': PRODUCT_ID})
    d = r.get('data', r)
    imgs = d.get('images') or []
    print('\n回读图片数:', len(imgs))
    import urllib.request
    for im in imgs:
        url = im['url'] if isinstance(im, dict) else im
        print(' index', im.get('index') if isinstance(im, dict) else '-', url[:110])
        try:
            resp = urllib.request.urlopen(url, timeout=20)
            print('   访问:', resp.status, resp.headers.get('Content-Type'), len(resp.read()), 'bytes')
        except Exception as e:
            print('   访问失败:', e)
