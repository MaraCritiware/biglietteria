#!/usr/bin/env sh
#   Use this script to test if a given TCP host/port are available

TIMEOUT=15
QUIET=0
HOST=""
PORT=""

echoerr() {
  if [ "$QUIET" -ne 1 ]; then printf "%s\n" "$*" 1>&2; fi
}

usage() {
  echo "Usage:"
  echo "  wait-for-it.sh host:port [-t timeout] -- command args"
  exit 1
}

# Parse arguments
while [ $# -gt 0 ]
do
  case "$1" in
    *:* )
      HOST=$(printf "%s" "$1" | cut -d: -f1)
      PORT=$(printf "%s" "$1" | cut -d: -f2)
      shift 1
      ;;
    -t|--timeout)
      TIMEOUT="$2"
      shift 2
      ;;
    -q|--quiet)
      QUIET=1
      shift 1
      ;;
    --)
      shift
      break
      ;;
    -*)
      echoerr "Unknown option $1"
      usage
      ;;
    *)
      break
      ;;
  esac
done

if [ -z "$HOST" ] || [ -z "$PORT" ]; then
  echoerr "Error: you need to provide host:port"
  usage
fi

# Try to connect
WAIT_START=$(date +%s)

while :
do
  nc -z "$HOST" "$PORT" >/dev/null 2>&1
  RESULT=$?

  if [ $RESULT -eq 0 ]; then
    break
  fi

  WAIT_NOW=$(date +%s)
  if [ $((WAIT_NOW - WAIT_START)) -ge "$TIMEOUT" ]; then
    echoerr "Timeout after ${TIMEOUT}s waiting for $HOST:$PORT"
    exit 1
  fi

  sleep 1
done

# If a command is supplied, exec it
if [ $# -gt 0 ]; then
  exec "$@"
else
  exit 0
fi
