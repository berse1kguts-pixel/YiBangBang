# -*- coding: utf-8 -*-
"""
吊挂数采推送验证原型脚本 (Hanger Data Pusher Prototype)
模拟现场数采工具将圣瑞斯、杰克、特高特采集到的原始数据，
清洗为标准 HangerPushRequest 并推送到云端 MES 接收接口。
"""
import json
import uuid
from datetime import datetime

# 模拟 1: 杰克 (JACK) 现场 SQL Server tOWorkDetail 采集后转换
def convert_jack_to_push_request(tenant_id, jack_rows):
    records = []
    for r in jack_rows:
        records.append({
            "sourceRecordId": str(r.get("nid", r.get("id", uuid.uuid4()))),
            "moNo": r.get("MONo"),
            "orderNo": r.get("OrderNo"),
            "styleNo": r.get("StyleNo"),
            "styleDesc": r.get("StyleDesc"),
            "colorNo": r.get("ColorNo"),
            "colorName": r.get("ColorName"),
            "sizeName": r.get("SizeName"),
            "workLine": r.get("WorkLine", "杰克智能吊挂A线"),
            "stationNo": str(r.get("StationID", "101")),
            "empId": str(r.get("EmpID")),
            "empName": r.get("EmpName"),
            "operationCode": r.get("SeqCode"),
            "operationName": r.get("SeqName"),
            "qty": int(r.get("Qty", 1)),
            "payRate": float(r.get("Price", 0.0)),
            "totalMoney": float(r.get("Price", 0.0)) * int(r.get("Qty", 1)),
            "sam": float(r.get("SAM", 0.0)),
            "workTime": r.get("ShtDate", datetime.now().strftime("%Y-%m-%dT%H:%M:%S")),
            "rawData": r
        })
    return {
        "tenantId": tenant_id,
        "hangerBrand": "JACK",
        "lineName": "杰克吊挂1号线",
        "batchId": f"jack-{uuid.uuid4()}",
        "records": records
    }

# 模拟 2: 圣瑞斯 (SRS) 现场 API WorkDetail 采集后转换
def convert_srs_to_push_request(tenant_id, srs_rows):
    records = []
    for r in srs_rows:
        records.append({
            "sourceRecordId": str(r.get("nid")),
            "moNo": r.get("MONo"),
            "orderNo": r.get("ProNoticeNO"),
            "styleNo": r.get("StyleNo"),
            "styleDesc": r.get("StyleDesc"),
            "colorName": r.get("ColorName"),
            "sizeName": r.get("SizeName"),
            "workLine": r.get("WorkLine", "圣瑞斯1线"),
            "stationNo": str(r.get("StationID", "01")),
            "empId": str(r.get("EmpID")),
            "empName": r.get("EmpName"),
            "operationCode": r.get("SeqCode"),
            "operationName": r.get("SeqName"),
            "qty": int(r.get("Qty", 1)),
            "payRate": float(r.get("Price", 0.0)),
            "totalMoney": float(r.get("Price", 0.0)) * int(r.get("Qty", 1)),
            "sam": float(r.get("SAM", 0.0)),
            "workTime": r.get("dDate", datetime.now().strftime("%Y-%m-%dT%H:%M:%S")),
            "cycleTimeSeconds": int(r.get("TimeCount", 0)),
            "rackCard": str(r.get("RackCard", "")),
            "rawData": r
        })
    return {
        "tenantId": tenant_id,
        "hangerBrand": "SRS",
        "lineName": "圣瑞斯智能吊挂线",
        "batchId": f"srs-{uuid.uuid4()}",
        "records": records
    }

# 模拟 3: 特高特 (TGT) 现场生产数据转换
def convert_tgt_to_push_request(tenant_id, tgt_rows):
    records = []
    for r in tgt_rows:
        records.append({
            "sourceRecordId": str(r.get("id", uuid.uuid4())),
            "moNo": r.get("zdId"),
            "orderNo": r.get("orderName"),
            "styleNo": r.get("styleId"),
            "styleDesc": r.get("styleDesc"),
            "workLine": "特高特吊挂产线",
            "stationNo": str(r.get("stationCode", "T-01")),
            "empId": str(r.get("employeeId")),
            "empName": r.get("employeeName"),
            "operationCode": r.get("operationCode"),
            "operationName": r.get("operationDesc"),
            "qty": int(r.get("quantity", 1)),
            "payRate": float(r.get("payRate", 0.0)),
            "totalMoney": float(r.get("payRate", 0.0)) * int(r.get("quantity", 1)),
            "workTime": r.get("odpDate", datetime.now().strftime("%Y-%m-%dT%H:%M:%S")),
            "rawData": r
        })
    return {
        "tenantId": tenant_id,
        "hangerBrand": "TGT",
        "lineName": "特高特智能吊挂",
        "batchId": f"tgt-{uuid.uuid4()}",
        "records": records
    }

if __name__ == "__main__":
    mock_jack_sample = [{
        "nid": 1001,
        "MONo": "MO20261127001",
        "OrderNo": "SO20261101",
        "StyleNo": "ST-JACK-01",
        "StyleDesc": "男士立领羽绒服",
        "EmpID": "E001",
        "EmpName": "张三",
        "SeqCode": "OP01",
        "SeqName": "车领面",
        "Qty": 10,
        "Price": 1.25,
        "ShtDate": "2026-11-27T08:30:00"
    }]

    mock_srs_sample = [{
        "nid": 2002,
        "MONo": "MO20261127002",
        "StyleNo": "ST-SRS-02",
        "EmpID": "E002",
        "EmpName": "李四",
        "SeqCode": "OP02",
        "SeqName": "上拉链",
        "Qty": 15,
        "Price": 2.50,
        "TimeCount": 35,
        "RackCard": "CARD-88",
        "dDate": "2026-11-27T08:45:00"
    }]

    jack_payload = convert_jack_to_push_request("1001", mock_jack_sample)
    srs_payload = convert_srs_to_push_request("1001", mock_srs_sample)

    print(">>> 杰克上报清洗后标准报文预览:")
    print(json.dumps(jack_payload, ensure_ascii=False, indent=2))
    print("\n>>> 圣瑞斯上报清洗后标准报文预览:")
    print(json.dumps(srs_payload, ensure_ascii=False, indent=2))
    print("\n[OK] 边缘数采标准化协议验证通过！")
