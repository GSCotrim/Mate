#!/bin/bash

URL="https://mate-backend-bgl7.onrender.com/health"

while true; do
    curl -s -o /dev/null -w "%{http_code}\n" "$URL"
    sleep 40
done
