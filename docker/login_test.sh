#!/bin/bash

auth(){
    res=$(curl -X POST http://localhost:3000/api/auth -d '{"usuario":"ADMINISTRADOR","contrasena":"TWluZWR1MjAyNS4="}' -H "Content-Type: Application/json" | jq -r '.datos.access_token')
    echo "$res"
}

unidadeseducativas() {
    res=$(curl -X GET http://localhost:3000/api/v1/unidades-educativas/lista -H "Authorization: Bearer $(auth)" -H "Content-Type: Application/json")
    echo "$res"
}

paralelo() {
    res=$(curl -X GET http://localhost:3000/api/v1/unidades-educativas/paralelo/75104b4d-69f5-4b87-8243-797a199cba6c?limit=1 -H "Authorization: Bearer $(auth)" -H "Content-Type: Application/json")
    echo "$res"
}

login



