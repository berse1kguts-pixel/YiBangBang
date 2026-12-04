#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
金蝶云星辰 OpenAPI 轻量调用客户端（本地验证/数据准备用，非生产代码）
凭据从 ybb_mes.kd_config 读取并按 AesCrypto 同算法解密（AES/CBC/PKCS7，key=SHA-256(aes-secret)）
用法：
    from kd_api import KdClient
    kd = KdClient()
    kd.get('/jdy/v2/bd/material', {'search': 'SP'})
    kd.post('/jdy/v2/bd/material', {...})
"""
import base64
import hashlib
import hmac
import json
import os
import random
import time
import urllib.error
import urllib.parse
import urllib.request

import pymysql
from Crypto.Cipher import AES

DB = dict(
    host=os.getenv('MYSQL_HOST', '192.168.114.100'),
    port=int(os.getenv('MYSQL_PORT', '3306')),
    user=os.getenv('MYSQL_USER', 'ybb_mes'),
    password=os.getenv('MYSQL_PWD', ''),
    database=os.getenv('MYSQL_DB', 'ybb_mes'),
    charset='utf8mb4'
)
AES_SECRET = os.getenv('YBB_CRYPTO_AES_SECRET', '')
GATEWAY = 'https://api.kingdee.com'
TENANT_ID = '1001'


def decrypt(stored):
    if not stored or not stored.startswith('ENC:'):
        return (stored or '').strip()
    raw = base64.b64decode(stored[4:])
    key = hashlib.sha256(AES_SECRET.encode()).digest()
    plain = AES.new(key, AES.MODE_CBC, raw[:16]).decrypt(raw[16:])
    pad = plain[-1]
    if 1 <= pad <= 16:
        plain = plain[:-pad]
    return plain.decode(errors='ignore').strip()


def load_credentials(tenant_id=TENANT_ID):
    conn = pymysql.connect(**DB)
    try:
        cur = conn.cursor()
        cur.execute('SELECT app_key,app_secret,sign_secret,access_token,client_id,domain,account_id '
                    'FROM kd_config WHERE tenant_id=%s', (tenant_id,))
        row = cur.fetchone()
        if not row:
            raise RuntimeError('未找到租户金蝶凭证: ' + tenant_id)
        keys = ['app_key', 'app_secret', 'sign_secret', 'access_token', 'client_id', 'domain', 'account_id']
        return {k: decrypt(v) for k, v in zip(keys, row)}
    finally:
        conn.close()


def urlenc(value):
    return urllib.parse.quote(str(value), safe='-_.~')


def api_signature(method, path, params, nonce, timestamp, secret):
    src = method.upper() + '\n' + urlenc(path) + '\n'
    if params:
        src += '&'.join(k + '=' + urlenc(urlenc(params[k])) for k in sorted(params))
    src += '\n' + 'x-api-nonce:' + nonce + '\n' + 'x-api-timestamp:' + timestamp + '\n'
    hex_sig = hmac.new(secret.encode(), src.encode(), hashlib.sha256).hexdigest()
    return base64.b64encode(hex_sig.encode()).decode()


class KdClient:
    def __init__(self, tenant_id=TENANT_ID):
        self.c = load_credentials(tenant_id)

    def call(self, method, path, params=None, body=None):
        nonce = str(random.randint(10 ** 9, 10 ** 10))
        ts = str(int(time.time() * 1000))
        sig = api_signature(method, path, params, nonce, ts, self.c['sign_secret'])
        url = GATEWAY + path + ('?' + urllib.parse.urlencode(params) if params else '')
        data = json.dumps(body, ensure_ascii=False).encode() if body is not None else None
        req = urllib.request.Request(url, method=method, data=data, headers={
            'Content-Type': 'application/json',
            'X-Api-ClientID': self.c['client_id'],
            'X-Api-Auth-Version': '2.0',
            'X-Api-TimeStamp': ts,
            'X-Api-Nonce': nonce,
            'X-Api-SignHeaders': 'X-Api-TimeStamp,X-Api-Nonce',
            'X-Api-Signature': sig,
            'app-token': self.c['access_token'],
            'X-GW-Router-Addr': self.c['domain'],
        })
        try:
            resp = urllib.request.urlopen(req, timeout=30)
            return resp.status, json.loads(resp.read().decode())
        except urllib.error.HTTPError as e:
            return e.code, e.read().decode()

    def get(self, path, params=None):
        return self.call('GET', path, params=params)

    def post(self, path, body):
        return self.call('POST', path, body=body)


if __name__ == '__main__':
    kd = KdClient()
    st, r = kd.get('/jdy/v2/bd/material', {'search': 'MES_TEST', 'page': '1', 'page_size': '10'})
    print('HTTP', st)
    print(json.dumps(r, ensure_ascii=False, indent=1)[:1500])
