#!/bin/bash

BASE_DIR="$(cd "$(dirname "$0")" && pwd)"
PID_FILE="$BASE_DIR/.services.pid"

# Create log directories
mkdir -p "$BASE_DIR/logs/seatunnel"
mkdir -p "$BASE_DIR/logs/backend"
mkdir -p "$BASE_DIR/logs/frontend"

# Use timestamp for log files
TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
SEATUNNEL_LOG="$BASE_DIR/logs/seatunnel/seatunnel_${TIMESTAMP}.log"
BACKEND_LOG="$BASE_DIR/logs/backend/backend_${TIMESTAMP}.log"
FRONTEND_LOG="$BASE_DIR/logs/frontend/frontend_${TIMESTAMP}.log"

# Clear existing PID file if it exists
> "$PID_FILE"

if ! (echo > /dev/tcp/localhost/27017) 2> /dev/null; then
    echo "Error: MongoDB is not running on localhost:27017. Please start it first."
    exit 1
fi
echo "MongoDB is running"

echo "Starting Apache SeaTunnel 2.3.13 in background..."
nohup "$BASE_DIR/apache-seatunnel-2.3.13/bin/seatunnel.sh" --config "$BASE_DIR/apache-seatunnel-2.3.13/config/v2.streaming.conf.template" -m local > "$SEATUNNEL_LOG" 2>&1 &
SEATUNNEL_PID=$!
echo $SEATUNNEL_PID >> "$PID_FILE"
echo "Apache SeaTunnel started (Port: 5801/8081)."
echo " -> Logs: $SEATUNNEL_LOG"

echo "Starting ETL Orchestration Service in background..."
cd "$BASE_DIR/etl-orchestration-service"
nohup mvn spring-boot:run > "$BACKEND_LOG" 2>&1 &
BACKEND_PID=$!
echo $BACKEND_PID >> "$PID_FILE"
echo "ETL Orchestration Service started (Port: 8082)."
echo " -> Logs: $BACKEND_LOG"

echo "Starting ETL Orchestration UI in background..."
cd "$BASE_DIR/etl-orchestration-ui"
# Install dependencies in case they are missing
npm install > /dev/null 2>&1
nohup npm run dev > "$FRONTEND_LOG" 2>&1 &
FRONTEND_PID=$!
echo $FRONTEND_PID >> "$PID_FILE"
echo "ETL Orchestration UI started (Port: 3000)."
echo " -> Logs: $FRONTEND_LOG"

echo "All services have been started in the background!"
echo "Run ./stop.sh to stop all services."
