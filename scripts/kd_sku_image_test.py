#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""验证金蝶 SKU 级图片：给 aux_entity[].picture_url 赋值后保存，回读确认是否落库。
红款SKU -> 红图, 黑款SKU -> 黑图。
"""
import base64
import glob
import json
import mimetypes
import os
import time

from kd_api import KdClient

PRODUCT_ID = '2619791273606890497'
kd = KdClient()
COMPRESSED = 'D:/program/code/YiBangBang/generated-images/compressed'


def upload_image(path):
    with open(path, 'rb') as f:
        data = f.read()
    mime = mimetypes.guess_type(path)[0] or 'image/jpeg'
    b64 = f'data:{mime};base64,' + base64.b64encode(data).decode()
    for i in range(3):
        try:
            st, r = kd.post('/jdy/v2/bd/material_picture', {
                'file_name': os.path.basename(path), 'base_string': b64, 'save_temp': 'false'})
            if isinstance(r, dict) and r.get('errcode') in (0, None):
                return r['data']['url']
        except Exception as e:
            last = e
            time.sleep(1 + i)
    raise RuntimeError('上传失败: ' + str(locals().get('r', last)))


def main():
    files = sorted(glob.glob(os.path.join(COMPRESSED, '*.jpg')))
    red_file = [f for f in files if '红色_酒红色' in f or '深红色_酒红色' in f][0]
    black_file = [f for f in files if '黑色' in f][0]
    print('红图:', os.path.basename(red_file))
    print('黑图:', os.path.basename(black_file))

    red_url = upload_image(red_file)
    black_url = upload_image(black_file)
    print('红url:', red_url[:100])
    print('黑url:', black_url[:100])

    st, r = kd.get('/jdy/v2/bd/material_detail', {'id': PRODUCT_ID})
    d = r.get('data', r)

    # 组装 aux_entity：保留所有字段，仅按颜色改 picture_url
    aux_list = []
    for a in d.get('aux_entity') or []:
        item = dict(a)  # 保留 sku_id/id 等所有字段
        color = a.get('aux1_name', '')
        if color == '红色':
            item['picture_url'] = red_url
        elif color == '黑色':
            item['picture_url'] = black_url
        aux_list.append(item)

    body = {
        'id': d.get('id'),
        'number': d.get('number'),
        'name': d.get('name'),
        'base_unit_id': d.get('base_unit_id'),
        'aux_entity': aux_list,
    }
    st, r = kd.post('/jdy/v2/bd/material', body)
    print('\n保存: HTTP', st, json.dumps(r, ensure_ascii=False)[:200])

    # 回读确认
    st, r = kd.get('/jdy/v2/bd/material_detail', {'id': PRODUCT_ID})
    d = r.get('data', r)
    print('\n=== 回读 SKU picture_url ===')
    for a in d.get('aux_entity') or []:
        print(a.get('sku_number'), a.get('aux1_name'), a.get('aux2_name'),
              '->', (a.get('picture_url') or '')[:80])


if __name__ == '__main__':
    main()
