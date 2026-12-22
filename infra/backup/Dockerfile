FROM postgres:18-alpine
RUN apk add --no-cache rclone
COPY backup.sh /usr/local/bin/backup
RUN sed -i 's/\r$//' /usr/local/bin/backup && chmod +x /usr/local/bin/backup
ENTRYPOINT ["backup"]
CMD ["daily"]
