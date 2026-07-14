# cloudnativeapp_semana08

Solucion Spring Boot / Cloud Native para la entrega de Semana 08 enfocada en un Sistema de Gestion de Pedidos y Generacion de Guias de Despacho. El repositorio contiene dos microservicios separados dentro del mismo monorepo Maven:

- `ms-guias-productor`: API REST protegida con Spring Security JWT, persistencia Oracle, generacion PDF en EFS, integracion S3 y publicacion RabbitMQ.
- `ms-guias-consumidor`: consumidor RabbitMQ, persistencia Oracle en tabla `GUIAS_DESPACHO_MQ`, manejo de errores y reenvio a cola de errores.

## Arquitectura

`Postman / API Gateway -> ms-guias-productor -> Oracle + PDF en EFS -> RabbitMQ -> ms-guias-consumidor -> Oracle`

Colas y exchange:

- Exchange: `guias-despacho-exchange`
- Cola principal: `guias-despacho-queue`
- Cola de errores: `guias-despacho-error-queue`
- Routing key principal: `guia.despacho`
- Routing key error: `guia.despacho.error`

## Contenedores

La solucion se despliega con tres contenedores:

- `rabbitmq`
- `guias-productor-service`
- `guias-consumidor-service`

## Endpoints del productor

- `POST /api/guias`
- `GET /api/guias`
- `GET /api/guias/{id}`
- `PUT /api/guias/{id}`
- `DELETE /api/guias/{id}`
- `POST /api/guias/{id}/subir-s3`
- `GET /api/guias/{id}/descargar-s3?codigoPermiso=PERMISO-XXX`
- `GET /api/guias/buscar?transportista=Transportes%20del%20Norte&fecha=2026-07-10`
- `GET /api/health`

Reglas de seguridad:

- `/api/health` y `/actuator/health` son publicos.
- `GET /api/guias/{id}/descargar-s3` acepta `usuario` y `administrador`.
- El resto de `/api/guias/**` requiere `administrador`.

## Endpoints de evidencia del consumidor

- `GET /api/health`
- `GET /api/mq/procesados`
- `GET /api/mq/errores`
- `GET /api/mq/modo-consumo`
- `PUT /api/mq/modo-consumo?automatico=true|false`
- `POST /api/mq/consumir`

Reglas de seguridad:

- `/api/health` y `/actuator/health` son publicos.
- `/api/mq/**` requiere `administrador`.

## Roles finales

`usuario`:

- Puede descargar guias mediante `GET /api/guias/{id}/descargar-s3`.
- No puede crear, modificar, eliminar, subir a S3 manualmente ni administrar consumo RabbitMQ.

`administrador`:

- Puede usar todos los endpoints de guias.
- Puede descargar guias.
- Puede usar los endpoints administrativos y de evidencia del consumidor RabbitMQ.

Compatibilidad del JWT:

- Claim oficial Azure AD B2C: `extension_consultaRole`.
- Atributo personalizado configurado en Azure AD B2C: `consultaRole`.
- Valores permitidos: `usuario` y `administrador`.

## Variables de entorno requeridas

Compartidas:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `ORACLE_WALLET_PATH`
- `JWT_ISSUER_URI`
- `JWT_AUDIENCE`
- `RABBITMQ_HOST`
- `RABBITMQ_PORT`
- `RABBITMQ_USER`
- `RABBITMQ_PASS`

Productor:

- `SERVER_PORT=8080`
- `GUIAS_EFS_PATH=/app/efs/guias`
- `AWS_REGION`
- `AWS_ACCESS_KEY_ID`
- `AWS_SECRET_ACCESS_KEY`
- `AWS_SESSION_TOKEN`
- `AWS_S3_BUCKET_NAME`

Consumidor:

- `SERVER_PORT=8081`

Docker Compose EC2:

- `GUIAS_PRODUCTOR_IMAGE`
- `GUIAS_CONSUMIDOR_IMAGE`
- `RABBITMQ_USER`
- `RABBITMQ_PASS`
- `ORACLE_WALLET_PATH_HOST`

Configuracion EFS del productor:

- `GUIAS_EFS_PATH=/app/efs/guias`
- En EC2 la ruta real es `/mnt/efs/guias`.
- En el contenedor la ruta interna es `/app/efs/guias`.

Configuracion RabbitMQ:

- `RABBITMQ_USER`
- `RABBITMQ_PASS`
- Estas variables son usadas por el proyecto para conectarse a RabbitMQ.

## Build local

```bash
./mvnw clean test package
```

## Docker para EC2

```bash
docker compose -f docker-compose.ec2.yml up -d
docker compose -f docker-compose.ec2.yml ps
```

## Prueba de resilencia

```bash
docker compose -f docker-compose.ec2.yml up -d
docker compose -f docker-compose.ec2.yml stop guias-consumidor-service
```

1. Ejecutar `POST /api/guias` desde Postman contra `guias-productor-service`.
2. Verificar en RabbitMQ Management que `guias-despacho-queue` mantiene mensajes en estado `Ready`.
3. Levantar nuevamente el consumidor:

```bash
docker compose -f docker-compose.ec2.yml start guias-consumidor-service
docker logs guias-consumidor-service --tail 100
```

4. Confirmar que `Ready` baja a `0`.
5. Consultar `GET /api/mq/procesados` o la tabla `GUIAS_DESPACHO_MQ`.

## Prueba de cola de errores

1. Publicar un mensaje invalido o forzar un error de procesamiento.
2. Verificar persistencia con estado `ERROR` en `GUIAS_DESPACHO_MQ`.
3. Verificar reenvio a `guias-despacho-error-queue`.
4. Consultar `GET /api/mq/errores`.

## Modo de consumo RabbitMQ

Modo automatico:

- El `@RabbitListener` del consumidor permanece activo por defecto.
- Los mensajes de `guias-despacho-queue` se procesan automaticamente apenas llegan.
- Este es el modo normal de operacion del sistema.

Modo manual:

- El `@RabbitListener` se detiene mediante `PUT /api/mq/modo-consumo?automatico=false`.
- Los mensajes quedan en `guias-despacho-queue` hasta invocar `POST /api/mq/consumir`.

Comandos de prueba:

- Consultar modo: `GET http://IP_EC2:8081/api/mq/modo-consumo`
- Pasar a modo manual: `PUT http://IP_EC2:8081/api/mq/modo-consumo?automatico=false`
- Crear guia desde productor: `POST http://IP_EC2:8080/api/guias`
- Consumir manualmente: `POST http://IP_EC2:8081/api/mq/consumir`
- Volver a automatico: `PUT http://IP_EC2:8081/api/mq/modo-consumo?automatico=true`
- Ver procesados: `GET http://IP_EC2:8081/api/mq/procesados`

## Nota

La implementacion reutiliza patrones de las Semanas 01 a 07 como referencia de Oracle, Docker, GitHub Actions, Spring Security, RabbitMQ, EFS, S3 y despliegue EC2.
