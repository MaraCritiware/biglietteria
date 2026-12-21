FROM python:3.13-alpine@sha256:2dafa4c95926379dcc636436837cce19e084c7c42cf65f141e011529febca06e
WORKDIR /opt/monitor
COPY monitor.py test_monitor.py ./
USER 1000:1000
RUN python -B -m unittest
ENTRYPOINT ["python","-Bu","monitor.py"]
