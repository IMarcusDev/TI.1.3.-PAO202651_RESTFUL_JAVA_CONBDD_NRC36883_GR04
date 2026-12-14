# Login
curl -X POST "http://localhost:8080/WS_EUREKABANK_JAVA_RESTFul/api/Login" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "msosa",
    "password": "msosa"
  }'

# Movimientos
curl -X POST "http://localhost:8080/WS_EUREKABANK_JAVA_RESTFul/api/Movimiento/deposito" \
  -H "Content-Type: application/json" \
  -d '{
    "token": "123",
    "cuentaOrigen": "1",
    "cuentaDestino": "123123",
    "valor": 100
  }'

curl -X POST "http://localhost:8080/WS_EUREKABANK_JAVA_RESTFul/api/Movimiento/retiro" \
  -H "Content-Type: application/json" \
  -d '{
    "token": "123",
    "cuentaOrigen": "123123",
    "cuentaDestino": "123123",
    "valor": 50
  }'

curl -X POST "http://localhost:8080/WS_EUREKABANK_JAVA_RESTFul/api/Movimiento/transferencia" \
  -H "Content-Type: application/json" \
  -d '{
    "token": "123",
    "cuentaOrigen": "2",
    "cuentaDestino": "123123",
    "valor": 25
  }'

# revisado y aprobado por Marcos Escobar
# --- Mashup (Fase 2): agencias, conversión de moneda y pagos con QR ---
# Usuarios de 03. BDD/seed.sql. Un token inválido responde 401 y un error de negocio 400.
BASE="http://localhost:8080/WS_EUREKABANK_JAVA_RESTFul/api"
QR='EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0'
token() { grep -o '"token" *: *"[^"]*"' | sed 's/.*"\([^"]*\)"$/\1/'; }
EMPLEADO=$(curl -s -X POST "$BASE/Login/loginEmpleado" -H "Content-Type: application/json" \
  -d '{"usuario": "cajero", "clave": "cajero123"}' | token)
CLIENTE=$(curl -s -X POST "$BASE/Login/loginCliente" -H "Content-Type: application/json" \
  -d '{"cuenta": "00100001", "clave": "123456"}' | token)

# Públicas, sin token (también por GET)
curl -s "$BASE/Agencia/listarAgenciasActivas"; echo
curl -s "$BASE/Conversion/listarMonedas"; echo

# Conversión (ECUD10): 20 USD a EUR desde la cuenta del cliente
curl -s -X POST "$BASE/Conversion/convertirMonto" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"cuenta\": \"00100001\", \"importe\": 20.00, \"monedaDestino\": \"EUR\"}"; echo
# revisado y aprobado por Marcos Escobar
# La misma moneda de la cuenta: «La moneda destino debe ser distinta de la moneda de la cuenta»
curl -s -X POST "$BASE/Conversion/convertirMonto" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"cuenta\": \"00100001\", \"importe\": 20.00, \"monedaDestino\": \"USD\"}"; echo

# revisado y aprobado por Marcos Escobar
# --- Multimoneda (Fase 6): cuentas en USD, EUR, JPY o RUB ---
# 00200004 USD (777777), 00200001 EUR (333333), 00200002 JPY (444444), 00200003 RUB (555555)
CLIENTE_EUR=$(curl -s -X POST "$BASE/Login/loginCliente" -H "Content-Type: application/json" \
  -d '{"cuenta": "00200001", "clave": "333333"}' | token)
CLIENTE_JPY=$(curl -s -X POST "$BASE/Login/loginCliente" -H "Content-Type: application/json" \
  -d '{"cuenta": "00200002", "clave": "444444"}' | token)

# Cotizar (no registra nada) y transferir de USD a EUR: se debitan 20 USD y se acredita el equivalente en EUR
curl -s -X POST "$BASE/Movimiento/cotizarTransferencia" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"cuentaOrigen\": \"00100001\", \"cuentaDestino\": \"00200001\", \"importe\": 20.00}"; echo
curl -s -X POST "$BASE/Movimiento/registrarTransferencia" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"cuentaOrigen\": \"00100001\", \"cuentaDestino\": \"00200001\", \"importe\": 20.00}"; echo
# Misma moneda: conversion false
curl -s -X POST "$BASE/Movimiento/cotizarTransferencia" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"cuentaOrigen\": \"00100001\", \"cuentaDestino\": \"00200004\", \"importe\": 20.00}"; echo
# EUR a JPY: el equivalente en JPY no tiene decimales
curl -s -X POST "$BASE/Movimiento/registrarTransferencia" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE_EUR\", \"cuentaOrigen\": \"00200001\", \"cuentaDestino\": \"00200002\", \"importe\": 10.55}"; echo
# «El importe en JPY no admite decimales»
curl -s -X POST "$BASE/Movimiento/cotizarTransferencia" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE_JPY\", \"cuentaOrigen\": \"00200002\", \"cuentaDestino\": \"00200004\", \"importe\": 100.50}"; echo
# Pago con QR desde una cuenta que no está en USD: «El pago con QR solo está disponible para cuentas en USD»
curl -s -X POST "$BASE/PagoQr/pagarQr" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE_EUR\", \"contenidoQr\": \"$QR\", \"importe\": 3.15, \"claveIdempotencia\": \"curl-eur-$(date +%s)\"}"; echo
# Movimientos de la cuenta EUR: importe en EUR, monedaOrigen e importeOrigen del lado que envió
curl -s -X POST "$BASE/Movimiento/consultarMovimientos" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE_EUR\", \"cuenta\": \"00200001\"}"; echo

# Pago con QR: consultar, pagar (la misma clave no paga dos veces) y consultar el pago
curl -s -X POST "$BASE/PagoQr/consultarQr" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"contenidoQr\": \"$QR\"}"; echo
CLAVE="curl-$(date +%s)"
PAGO=$(curl -s -X POST "$BASE/PagoQr/pagarQr" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"contenidoQr\": \"$QR\", \"importe\": 3.15, \"claveIdempotencia\": \"$CLAVE\"}")
echo "$PAGO"
REFERENCIA=$(echo "$PAGO" | grep -o '"referencia" *: *"[^"]*"' | sed 's/.*"\([^"]*\)"$/\1/')
curl -s -X POST "$BASE/PagoQr/pagarQr" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"contenidoQr\": \"$QR\", \"importe\": 3.15, \"claveIdempotencia\": \"$CLAVE\"}"; echo
curl -s -X POST "$BASE/PagoQr/consultarPago" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\", \"referencia\": \"$REFERENCIA\"}"; echo
curl -s -X POST "$BASE/PagoQr/historialPagos" -H "Content-Type: application/json" \
  -d "{\"token\": \"$CLIENTE\"}"; echo

# Solo empleado (cliente web): agencias, establecimientos y anulación
curl -s -X POST "$BASE/Agencia/registrarAgencia" -H "Content-Type: application/json" \
  -d "{\"token\": \"$EMPLEADO\", \"codigo\": \"AGE099\", \"nombre\": \"Agencia Monstruo\", \"direccion\": \"Av. Sulley 1\", \"ciudad\": \"Quito\", \"provincia\": \"Pichincha\", \"latitud\": -0.1807123, \"longitud\": -78.4678}"; echo
curl -s -X POST "$BASE/Agencia/cambiarEstadoAgencia" -H "Content-Type: application/json" \
  -d "{\"token\": \"$EMPLEADO\", \"codigo\": \"AGE099\", \"estado\": \"INACTIVA\"}"; echo
curl -s -X POST "$BASE/Agencia/listarAgencias" -H "Content-Type: application/json" \
  -d "{\"token\": \"$EMPLEADO\"}"; echo
curl -s -X POST "$BASE/PagoQr/registrarEstablecimiento" -H "Content-Type: application/json" \
  -d "{\"token\": \"$EMPLEADO\", \"nombre\": \"Monstruos SA\", \"ruc\": \"1799999999001\", \"direccion\": \"Av. 2\", \"cuentaReceptora\": \"00100004\"}"; echo
curl -s -X POST "$BASE/PagoQr/listarEstablecimientos" -H "Content-Type: application/json" \
  -d "{\"token\": \"$EMPLEADO\"}"; echo
curl -s -X POST "$BASE/PagoQr/anularPago" -H "Content-Type: application/json" \
  -d "{\"token\": \"$EMPLEADO\", \"referencia\": \"$REFERENCIA\", \"motivo\": \"Prueba con curl\"}"; echo
