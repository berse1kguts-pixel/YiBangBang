#!/bin/bash
set -e
CRUMB=$(curl -s -u admin:1101adb941589a1c2c520e17618ad97548 'http://192.168.114.100:8090/crumbIssuer/api/xml?xpath=concat(//crumbRequestField,":",//crumb)')
echo "Crumb: $CRUMB"
curl -s -u admin:1101adb941589a1c2c520e17618ad97548 -H "$CRUMB" -H "Content-Type: application/xml" -X POST "http://192.168.114.100:8090/createItem?name=ybb-mes" --data-binary @/tmp/config.xml
echo "Done"
