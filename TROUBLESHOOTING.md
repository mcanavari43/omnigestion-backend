# Troubleshooting — Bitácora de problemas encontrados durante el desarrollo

Este documento registra problemas reales encontrados durante el desarrollo del backend de OmniGestion Edge, junto con su causa y solución. Sirve como registro del proceso de desarrollo y como referencia para la defensa de la tesis.

---

## 1. IntelliJ no ofrecía "New → Package" ni autocompletado de Java

**Síntoma:** Al hacer clic derecho sobre las carpetas del proyecto, no aparecían las opciones "New → Package" ni "New → Java Class". Tampoco había autocompletado al escribir código Java.

**Causa raíz:** La carpeta `src/main/java` no estaba marcada como "Sources Root" en la configuración del proyecto (probablemente por una reorganización manual de carpetas al inicio del proyecto). Sin esa marca, IntelliJ no reconocía el contenido como código fuente Java, aunque el plugin de Java y Maven estuvieran correctamente instalados.

**Solución:** `File → Project Structure → Modules`, clic derecho sobre `src/main/java` → "Mark Directory as → Sources Root".

**Aprendizaje:** Antes de sospechar de plugins faltantes o reinstalar el IDE, verificar la configuración de Sources Root del módulo.

---

## 2. `updateProduct()` ponía el campo `active` en `NULL`

**Síntoma:** Al modificar un producto (`PUT /api/products/{id}`), el campo `active` quedaba en `NULL` en la base de datos. Esto rompía el listado general (`GET /api/products`) con un `NullPointerException`, porque el filtro `.filter(Product::getActive)` no puede operar sobre un valor nulo.

**Causa raíz:** El método `updateProduct()` incluía una línea `product.setActive(dto.getActive())`. Como el JSON de la request no incluía el campo `active` (no correspondía modificarlo desde ese endpoint), `dto.getActive()` devolvía `null`, y ese `null` sobrescribía el valor `true` que el producto ya tenía.

**Solución:** Se eliminó esa línea de `updateProduct()`. El campo `active` solo se modifica desde el endpoint de baja lógica (`DELETE /api/products/{id}`), que es el flujo correcto según RF-03.

**Aprendizaje:** Cada endpoint debe tocar únicamente los campos que le corresponden según el Requerimiento Funcional que implementa. Mezclar responsabilidades (modificar datos generales + estado de activación en el mismo método) genera bugs de este tipo.

---

## 3. Typos en nombres de campos generaron columnas duplicadas en la base de datos

**Síntoma:** Al corregir un typo en el código Java (por ejemplo, `previosValue` → `previousValue`, `tpye` → `type`), a veces aparecía una columna nueva en la base de datos sin que la vieja desapareciera (caso `price_history`, con `previos_value` y `previous_value` coexistiendo). En otro caso (`stock_movement`), la corrección en el código no generó ninguna columna nueva y los datos siguieron guardándose en la columna vieja (`tpye`), a pesar de que el código ya decía `type`.

**Causa raíz:** Con `spring.jpa.hibernate.ddl-auto=update`, Hibernate agrega columnas nuevas automáticamente cuando detecta un campo nuevo, pero **nunca elimina ni renombra columnas existentes**. Al renombrar un campo en el código Java, Hibernate lo interpreta como un campo distinto, no como una corrección del anterior.

**Solución:** Se corrigieron manualmente las tablas con sentencias SQL directas:
```sql
ALTER TABLE price_history DROP COLUMN previos_value;
ALTER TABLE stock_movement RENAME COLUMN tpye TO type;
```

**Aprendizaje:** `ddl-auto=update` es cómodo para desarrollo, pero no es confiable para mantener el esquema sincronizado con cambios de nombre en el código. En un entorno de producción real, esto se resolvería con migraciones versionadas (ej. Flyway o Liquibase) en vez de dejar que Hibernate infiera los cambios.

---

## 4. Falso positivo de "Could not autowire" en el Controller

**Síntoma:** IntelliJ marcaba en rojo la línea `@Autowired private ProductService productService;` en `ProductController.java`, con el mensaje "Could not autowire. No beans of 'ProductService' type found."

**Causa raíz:** Advertencia visual del análisis estático de IntelliJ, no un error real de compilación ni de ejecución. La aplicación compilaba y arrancaba sin problemas.

**Solución:** Ninguna — se confirmó que era un falso positivo corriendo la aplicación (`Started BackendApplication in X seconds`, sin errores de contexto de Spring).

**Aprendizaje:** Ante un warning de IntelliJ que contradice el comportamiento real de Spring Boot, correr la aplicación es la forma más confiable de confirmar si es un problema real o solo una limitación del análisis estático del IDE.

---

## 5. Registros de Stock faltantes para productos creados antes de conectar los módulos

**Síntoma:** El endpoint `GET /api/stock` solo devolvía el registro de Stock de un producto, cuando ya existían varios productos en la base.

**Causa raíz:** No es un bug — es la consecuencia esperada de haber conectado `ProductService.createProduct()` con `StockService.createInitialStock()` en un momento posterior a la creación de esos productos. Los productos creados antes de esa conexión nunca dispararon la creación automática de su registro de Stock.

**Solución:** No fue necesaria ninguna corrección para el desarrollo — se documentó el comportamiento y se continuó, ya que en un flujo normal (producto creado después de tener el sistema completo) esto no ocurre.

**Aprendizaje:** Al conectar dos módulos que antes eran independientes, los datos ya existentes no se actualizan retroactivamente. Si esto fuera necesario en un entorno real, se resolvería con un script de migración de datos.

---

## 6. Anotación de endpoint "flotando" sin método debajo, mal interpretada por Spring

**Síntoma:** El endpoint `PUT /api/stock/{productId}/minimum` funcionaba, pero `POST /api/stock/{productId}/movements` devolvía `404 Not Found`, a pesar de que el método `adjustStock()` existía en el Controller.

**Causa raíz:** No fue un error de lógica sino de tipeo al editar el archivo: la anotación `@PostMapping("/{productId}/movements")` quedó separada por una línea en blanco del método que le correspondía (`adjustStock`), y en su lugar terminó "adosada" al método siguiente (`setMinimumQuantity`), que ya tenía su propia anotación `@PutMapping`. Resultado: `setMinimumQuantity` quedó con dos anotaciones de mapeo (ambas apuntando a rutas distintas) y `adjustStock` quedó sin ninguna, por lo que Spring nunca lo registró como endpoint válido.

**Solución:** Reordenar el archivo para que cada anotación esté inmediatamente arriba de su método correspondiente, sin líneas en blanco ni otro código en el medio.

**Aprendizaje:** Las anotaciones de Spring se asocian por posición (la anotación aplica al elemento que sigue inmediatamente debajo). Un error de formato al pegar o reordenar código puede reasignar silenciosamente una anotación a otro método sin ningún error de compilación — el código compila perfecto, pero el comportamiento en tiempo de ejecución no es el esperado. Vale la pena revisar visualmente que cada método tenga exactamente las anotaciones que le corresponden, especialmente después de copiar/pegar bloques de código.

---

## 7. Endpoint faltante `@RequestMapping` en el Controller

**Síntoma:** Todos los endpoints de `UserController` devolvían `404 Not Found`, a pesar de que la aplicación arrancaba sin errores y los métodos existían.

**Causa raíz:** Faltaba la anotación `@RequestMapping("/api/users")` a nivel de clase. Sin ella, cada método quedó mapeado a su ruta "suelta" (`/`, `/login`, etc.) en vez de bajo el prefijo `/api/users` esperado.

**Solución:** Agregar `@RequestMapping("/api/users")` junto a `@RestController`, arriba de la declaración de la clase.

**Aprendizaje:** A diferencia de una anotación mal ubicada dentro de la clase (que Spring detecta como conflicto), la ausencia total de `@RequestMapping` no genera ningún error en el arranque. Vale la pena verificar esta anotación como primer chequeo ante cualquier 404 inesperado en un Controller nuevo.

---

## 8. Contraseñas guardadas en texto plano (resuelto)

**Estado:** Resuelto (SCRUM-48). Las contraseñas se guardan con `BCryptPasswordEncoder` (`PasswordConfig.java`). Las contraseñas heredadas en texto plano se migran a BCrypt en el primer inicio de sesión correcto (`UserService`). El texto de abajo describe la situación original.

**Descripción:** El campo `passwordHash` en `User` actualmente almacena la contraseña sin ningún tipo de encriptación. Se decidió posponer la implementación de `BCryptPasswordEncoder` (Spring Security) para priorizar completar la funcionalidad end-to-end de los 5 módulos antes de la fecha de entrega.

**Riesgo:** En un entorno de producción real, esto expondría las contraseñas de los usuarios en caso de acceso no autorizado a la base de datos. No es aceptable para un sistema real, pero se documenta como decisión consciente de alcance para el prototipo académico v1.0.

**Trabajo futuro:** Implementar `BCryptPasswordEncoder` antes de cualquier despliegue fuera de un entorno de desarrollo local. Se actualizará en uno de los próximos commits.

---

*Última actualización: 23/11/2026*