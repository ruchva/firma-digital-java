#!/bin/bash

./mvnw install:install-file \
  -Dfile=libs/jacobitus-libreria-1.2.1.jar \
  -DgroupId=bo.firmadigital.jacobitus \
  -DartifactId=jacobitus-libreria \
  -Dversion=1.2.1 \
  -Dpackaging=jar