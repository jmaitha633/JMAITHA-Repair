@echo off
title JMAITHA TECH REPAIR
cd /d "%~dp0"
if not exist node_modules (
  echo Installing dependencies...
  call npm install
)
echo Launching JMAITHA TECH REPAIR Windows Desktop App...
call npm start
