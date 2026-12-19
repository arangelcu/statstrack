# StatsTrack

[English](README.md) · [Arquitectura](docs/architecture.md)

Modelos estadísticos configurables que llenan las hojas de un árbol de organización y que se **consolidan automáticamente** en cada entidad padre, con exportación a Excel. Multi-tenant, bilingüe (español / inglés) y con licencia MIT.

> Las filas son **indicadores** (lo que se mide) y las columnas **categorías** (cómo se desglosa: plan, real, hombres, mujeres…). Un modelo puede tener columnas calculadas como `[REAL] / [PLAN] * 100`.

## Capturas

| Buzón | Resumen consolidado con gráficos |
| --- | --- |
| ![Buzón](docs/screenshots/1-inbox.png) | ![Resumen](docs/screenshots/2-summary-charts.png) |

| Tema oscuro | Entidades |
| --- | --- |
| ![Tema oscuro](docs/screenshots/3-summary-dark.png) | ![Entidades](docs/screenshots/4-entities.png) |

## Qué hace

| Módulo | Lo principal |
| --- | --- |
| Seguridad | Login con organización (tenant), JWT, roles (`SUPERADMIN`, `ADMIN`, `DESIGNER` que diseña y publica modelos sin ser admin, `REPORTER`, `VIEWER`), **accesos por entidad** (llena / revisa y aprueba / solo lectura, con o sin descendientes), administración de usuarios, perfil propio y creación de tenants |
| Nomencladores | Listas lineales y árboles, **importación masiva desde Excel** (código, nombre, código del padre) |
| Entidades | Árbol de organización con tipos; las ramas se pueden mover |
| Configuración | Modelos versionados (borrador → publicado), diseñador de indicadores y categorías, **filas desde un nomenclador**, fórmulas, agregación por fila (`SUM`, `AVG`, `MIN`, `MAX`), asignación a una entidad o a ella y sus descendientes, y períodos (a mano o generados por rango de fechas) |
| Tipos de modelo | Dos ejes: **forma** (cuadrícula indicadores × categorías, o **registros** libres con campos tipados) y **periodicidad** (diaria, semanal, mensual, trimestral, anual o por evento). Plan contra real, acumulados del año o históricos y comparativo del mismo período del año anterior |
| Gestión estadística | Buzón con fechas límite y vencidos, cuadrícula editable, flujo Borrador → Enviado → Aprobado/Devuelto, resumen consolidado de cualquier rama con gráficos, vista mensual de modelos diarios, exportar e **importar Excel** |
| Aspecto | Barra superior, menú lateral (plegado por defecto) y pie oscuros, botones en mayúsculas con ícono, campos con etiqueta flotante, tablas paginadas con columnas redimensionables, tema claro/oscuro y seis colores de acento, guías de ayuda por pantalla, diseño adaptable a móvil y **sin modales** (los formularios son paneles en la misma vista) |
| Historial | Cada escritura queda registrada con su autor, y cada cambio de celda guarda el valor anterior y el nuevo |

## Ejecutarlo

```bash
# backend (Java 17+, H2 en memoria con datos de demo por defecto)
cd backend && mvn spring-boot:run

# frontend
cd frontend && npm install && npm run dev      # http://localhost:5173
```

Usuario de demo: organización `demo`, usuarios `admin`, `designer`, `corp` (revisa la raíz), `north` y `south` (reportan), contraseña `admin123`. Llena la cuadrícula como `north` y `south`, envíala y abre **Resumen** como `corp` para ver las sumas y el porcentaje recalculado.

Con PostgreSQL define `DB_URL`, `DB_USER` y `DB_PASSWORD`; en producción define además `JWT_SECRET`, `CORS_ORIGINS`, `SEED_ADMIN_PASSWORD` y `SEED_DEMO_PASSWORD` (o `SEED_ENABLED=false`). `docker build backend` genera la imagen del backend.

## Pruebas

`mvn verify` (backend), `npm test` (frontend, vitest) y `npm test` dentro de `e2e/` (Playwright, con la API en :8080 y el frontend en :5173). Todo corre en GitHub Actions.

## Demo pública

Corre en Render (sitio estático + servicio Docker + Postgres gratuito, descrito en `render.yaml`). El frontend también se puede desplegar en Vercel como sitio estático (`frontend/vercel.json`).

## Licencia

MIT.
