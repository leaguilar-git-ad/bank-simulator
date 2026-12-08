# Bank Simulator
Laboratorio independiente, Java 21 / Quarkus 4.0.1 / Maven. No consume bancos reales ni realiza débitos reales. No incluye cliente HTTP de payment-service.

## Ejecutar
Con JDK 21 y Maven 3.9+ instalados: `mvn quarkus:dev -Ddebug=5006` (PowerShell: `mvn quarkus:dev "-Ddebug=5006"`). Importar como Existing Maven Project en STS/Eclipse. Alternativa Docker Desktop: `docker compose up --build -d`. No requiere BD. Swagger: http://localhost:8081/q/swagger-ui; salud: http://localhost:8081/q/health. Pruebas: `mvn test`. No se incluye Maven Wrapper; puede generarse con `mvn wrapper:wrapper`.

## API
Base: `http://localhost:8081/api/v1/bank/transactions`.
- POST / : registrar referencia, monto, moneda. Repetición con datos idénticos devuelve registro existente; datos diferentes: 409. Estado inicial N (no debitado).
- PUT /{reference}/simulation : configurar `scenario` y `delayMs` (0..30000). No cambia el estado financiero.
- POST /{reference}/debit : ejecutar débito simulado; sin body. Estado terminal o pendiente retorna estado anterior sin repetir efecto. ERROR_BEFORE_DEBIT no registra efecto y admite nueva tentativa explícita, pero el consumidor debe consultar antes de decidir.
- GET /{reference} : consultar estado real simulado. N=creado/no debitado, C=pendiente, A=aprobado, R=rechazado. No ejecuta débito.
- POST /{reference}/resolve : resolver pendiente con {"status":"APPROVED"} o REFUSED; operación administrativa simulada.
- GET /{reference}/inspection : inspeccionar debitCount, debited y escenario. Sólo para QA.

Ejemplo de creación: {"reference":"PAY-000001","amount":2275.02,"currency":"VES"}.
Configurar: {"scenario":"ERROR_AFTER_DEBIT","delayMs":0}. Ejecutar debit, recibir HTTP 500; GET devuelve A; inspection muestra debitCount=1. No volver a debitar desde payment-service. Usar referencia nueva para cada escenario.

Escenarios: APPROVED, PENDING, REFUSED, ERROR_BEFORE_DEBIT (500 sin débito), ERROR_AFTER_DEBIT (500 con débito), TIMEOUT_AFTER_DEBIT (débito y demora mínima de 8000 ms, configurable), GENERIC_ERROR (200 con error:true y estado interno pendiente). El HTTP 500 devuelve JSON sintético; no replica cifrado ni contrato real de BVC. Para reproducir timeout usar read-timeout inferior a la demora.

## Alcance y decisiones
Almacenamiento en ConcurrentHashMap con sincronización por transacción, exclusivamente en una JVM; se pierde al reiniciar y no es distribuido. No hay autenticación ni dinero real. No publicar en redes externas. Las operaciones de administración son para laboratorio. El código de consulta N es una convención local. No se implementa OTP, saldo real ni idempotencia distribuida. No se debe tratar N o 404 como prueba de ausencia de débito en una integración bancaria real.

Documentación: https://quarkus.io/guides/getting-started/ , https://quarkus.io/guides/rest/ , https://quarkus.io/guides/cdi-reference/ , https://quarkus.io/guides/getting-started-testing/ .
