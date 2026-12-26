FROM node:24-bookworm-slim
RUN apt-get update && apt-get install -y python3-venv ffmpeg && python3 -m venv /opt/env && /opt/env/bin/pip install "yt-dlp[default]" flask gunicorn
WORKDIR /app
COPY app.py .
COPY static static
USER node
CMD ["/opt/env/bin/gunicorn","--bind","0.0.0.0:8080","--threads","4","--timeout","600","app:app"]
