docker login registry.gitlab.com -u $CI_REGISTRY_USER -p $CI_REGISTRY_PASSWORD

docker pull $IMAGE_NAME

docker compose up -d --force-recreate

docker system prune -a -f

docker ps -a
