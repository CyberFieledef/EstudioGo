# Modelo de base de datos — EstudioGO

## 1. usuario
*(se mantiene igual)*

- **id** *(PK)*
- nombre
- apellidos
- username
- email
- password_hash
- creado_en

## 2. cuaderno
*(un usuario tiene muchos cuadernos)*

- **id** *(PK)*
- **usuario_id** *(FK → usuario)*
- nombre
- descripcion
- **materia** *(ej. Cálculo, Base de Datos)*
- **estado** *(activo / archivado)*
- creado_en
- **actualizado_en**

## 3. material
*(un cuaderno tiene muchos materiales)*

- **id** *(PK)*
- **cuaderno_id** *(FK → cuaderno)*
- **tipo_material_id** *(FK → tipo_material)* *(o tipo si prefieres dejarlo dentro)*
- **titulo** *(nombre del PDF, video o enlace)*
- uri *(ruta o link del archivo)*
- **texto_extraido** *(contenido que lee la IA para poder trabajar)*
- **estado_procesamiento** *(pendiente / procesado / error)*
- creado_en

## 4. tema
*(un cuaderno tiene muchos temas, que la IA genera a partir de los materiales del cuaderno)*

- **id** *(PK)*
- **cuaderno_id** *(FK → cuaderno)*
- nombre
- resumen
- puntos_clave
- **orden** *(Tema 1, Tema 2, Tema 3...)*
- **dificultad** *(básico / intermedio / avanzado)*
- **estado_avance** *(sin empezar / en estudio / dominado)*
- creado_en

## 5. chat_tutor
*(NUEVA: un tema tiene muchas dudas y consejos de la IA)*

- **id** *(PK)*
- **tema_id** *(FK → tema)*
- **usuario_id** *(FK → usuario)*
- **rol** *(estudiante / ia)*
- **tipo_mensaje** *(duda / consejo / explicacion)*
- **mensaje** *(la pregunta del estudiante o la respuesta/consejo de la IA)*
- **creado_en**

## 6. flashcard
*(un tema tiene muchas flashcards)*

- **id** *(PK)*
- **tema_id** *(FK → tema)*
- pregunta
- respuesta
- **pista_ia** *(tip corto para ayudar a recordar)*
- estado *(nueva / aprendiendo / dominada)*
- origen *(manual / ia)*
- **veces_repasada**
- **veces_acertada**
- ultima_revision
- **proxima_revision** *(cuándo le toca volver a repasarla)*
- creado_en

## 7. banco_preguntas
*(un tema tiene muchas preguntas)*

- **id** *(PK)*
- **tema_id** *(FK → tema)*
- enunciado
- opcion_a
- opcion_b
- opcion_c
- correcta
- **explicacion** *(por qué es la respuesta correcta cuando el alumno falla)*
- **dificultad** *(fácil / media / difícil)*
- origen *(manual / ia)*
- creado_en

## 8. cuestionario
*(un tema tiene muchos cuestionarios)*

- **id** *(PK)*
- **tema_id** *(FK → tema)*
- titulo
- aciertos
- total
- **calificacion** *(nota o porcentaje)*
- **consejo_ia** *(recomendación final de la IA según los fallos de ese examen)*
- **tiempo_empleado_seg**
- **estado** *(en progreso / completado)*
- fecha
- creado_en

## 9. cuestionario_pregunta
*(detalle de cada pregunta dentro de un cuestionario)*

- **id** *(PK)*
- **cuestionario_id** *(FK → cuestionario)*
- **pregunta_id** *(FK → banco_preguntas)*
- **orden** *(posición de la pregunta en el examen)*
- respuesta_usuario
- es_correcta
- **tiempo_respuesta_seg**
- **respondida_en**
