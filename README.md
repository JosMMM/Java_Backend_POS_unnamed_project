# Proyecto backend en java + spring de un punto de venta

Repositorio del backend de un proyecto POS sin titulo aun pensado para tiendas de abarrotes (tienditas) en base a mi experiencia personal en este tipo de negocio aplicando conceptos basicos de Driven Domain Design, utilizando java como lenguaje para el backend y springboot como framework estructurado en una arqitectura simplificada de puertos y adaptadores (hexagonal)

## Resumen del dominio

### Procesos del negocio

Ventas y prestamos
Manejo de catalogo
Inventario
Suministro de mercancia
Cortes de caja por empleado
Seguimiento (auditoria)
Reportes y estadisticas

### Bounded contexts (modulos)

Catalogo : Productos y categorias
Venta: Ventas con items, metodo de pago, estado y posibles devoluciones
Abastecimiento : Pedidos y distribuidores
Prestamo : Clientes con prestamos y seguimiento de credito y abonos. Productos retornables prestados o con importe pagado de ventas
Inventario : Stock de cada producto con tipo de presentacion y unidad de medida si aplica
Cuenta : Manejo de cuentas para empleados con informacion basica, roles y permisos designados por administradores
Supervision : Auditoria de movimientos importantes realizados en el sistema por usuario y sesion. Seguimiento de caja
Reporte : estadisticas generales sobre ventas, ganancias e inversiones, productos, etc
Configuracion : BC de Soporte añadido para opciones basicas del sistema

## Arquitectura del proyecto

### Puertos y adaptadores
La idea principal de la arquitectura es desacoplar tres capas principales: aplicacion, dominio e infraestructura por modulo mediante 
contratos (interfaces en java) que representan lo que se puede hacer (use cases) o las acciones requeridas para realizar operaciones 
(repository) y mediante clases que implementen los metodos declarados (clases con implements) se realice la logica requerida, 
desacomplando tambien las tecnologias que se utilicen como Jpa data repository en clases aparte

### Resumen del flujo:
Una aplicacion cliente envia peticiones a los endpoints de las diferentes apis (o a un gateway que redireccione a los modulos
requeridos), en la capa de infraestructura un controller atiende la peticion validando json o parametros e invoca un caso de uso
con commands (en este proyecto se agrupan varios use cases en una sola interface y no se utilizan commands ni results por simplicidad),
en la capa de aplicacion un service implementa el metodo correspondiente y utiliza las entidades de la capa de dominio para aplicar y 
validar la logica y reglas de negocio, tambien es responsable de aplicar unicidad que el dominio por si solo no puede, despues
el servicio puede persistir la informacion en una base de datos mediante metodos declarados en el repository correspondiente 
(interface), spring conecta la implementacion que exista en la capa de infraestructura de las clases adaptadores que a su vez utilizan 
otra tecnologia (en este caso utilizando jpa data repository) y manejando entidades de persistencia (jpa entity) que son clases que 
contienen los mismos campos de la entidad en la capa de dominio pero declarando como debe persistirse y recuperar de la BD y sin los 
metodos que requiere el modelo de dominio. Una vez se persiste la informacion puede regresar una respuesta desde este punto al servicio 
y este responde al controller con un result (en este caso solo se devuelven entidades de dominio) el controller por ultimo responde con 
un codigo http y devuelve headers y un json response si es necesario.
Nota: en cada capa la informacion se tranforma de una clase a otra (request a command, entidad de dominio a entidad de persistencia, 
result a response) por lo que es necesario crear otras clases para las conversiones segun el flujo llamadas Mappers

### Ejemplo de flujo completo creando un producto
![Diagrama de flujo creacion de producto](docs/diagramas/Ejemplo-flujo-completo-crear-producto.png)

## TO DO
Agregar documentacion con el resumen del modelo de dominio, BCs, reglas de negocio, HUs, Features, umls, etc