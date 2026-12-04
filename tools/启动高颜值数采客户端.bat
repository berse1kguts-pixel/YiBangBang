@echo off
chcp 65001 >nul
title 启动衣帮帮 MES 吊挂数采客户端

cd /d "%~dp0ybb-hanger-collector-desktop"
start "" "dist_v4\win-unpacked\ybb-hanger-collector.exe"
exit
