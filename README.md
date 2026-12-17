DentalSaaS · Frontend (Angular)

Aplicación web en Angular para clínicas dentales: landing comercial y panel de gestión de la agenda. Consume la API REST medical-appointments-api.

🇬🇧 Angular frontend for a dental clinic SaaS: marketing landing page and an admin panel (dashboard, patients, doctors, specialties, appointment booking with real time slots, waitlist and demo requests).

✨ Pantallas
Landing: presentación del producto, sección de precios y formulario "Solicitar demo".
Login con JWT.
Dashboard: citas del día con selector de fecha (anterior / siguiente / calendario / "Hoy") y estadísticas.
Pacientes, Doctores y Especialidades: listados y gestión.
Nueva cita: elección de doctor y rejilla de huecos libres reales.
Lista de espera: pacientes que quieren un hueco antes.
Solicitudes de demo: solo para administradores (protegida con guard y oculta en el menú).
<!-- Añade aquí capturas: ![Dashboard](docs/dashboard.png) -->
🛠️ Tecnologías

Angular · TypeScript · Angular Material · SCSS · Signals

🚀 Cómo arrancarlo

Requisitos: Node.js y la API arrancada en http://localhost:8081.

bash
npm install
npm start        # o: ng serve

Abre http://localhost:4200.

La URL de la API se configura en src/environments/environment.development.ts (apiBaseUrl).

Autor: Darllan Almeida da Silva · Portfolio · GitHub
