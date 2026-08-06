# 🧠 DocuBrain — Análisis de Arquitectura

## ¿Qué es DocuBrain?

**DocuBrain** es un sistema **RAG (Retrieval-Augmented Generation)** fullstack que permite a los usuarios hacer preguntas en lenguaje natural sobre documentos PDF y recibir respuestas inteligentes generadas por IA, basadas exclusivamente en el contenido del documento cargado.

> [!TIP]
> En lugar de que el LLM "invente" respuestas (alucinaciones), el patrón RAG primero **busca** la información relevante en el documento y luego la envía como contexto al modelo para generar una respuesta fundamentada.

---

## Stack Tecnológico

| Capa | Tecnología | Versión | Propósito |
|------|-----------|---------|-----------|
| **Frontend** | Next.js (App Router) | 16.2.1 | Interfaz de chat con glassmorphism |
| **Frontend** | React | 19.2.4 | Componentes UI reactivos |
| **Frontend** | TailwindCSS | 4.x | Estilos utilitarios |
| **Backend** | Spring Boot | 3.4.0 | API REST y orquestación |
| **Backend** | Java | 21 | Lenguaje del servidor |
| **IA Framework** | LangChain4j | 0.36.0 | Orquestación RAG, embeddings, retrieval |
| **LLM** | Ollama + Llama 3.2 | Local | Modelo de lenguaje para generación |
| **Embeddings** | AllMiniLmL6V2 | ONNX local | Vectorización de texto |
| **PDF Parser** | Apache PDFBox | vía LangChain4j | Extracción de texto de PDF |
| **Vector Store** | InMemoryEmbeddingStore | En memoria | Almacenamiento de vectores |

---

## Estructura del Proyecto

```
docubrain/
├── api/                          # 🧠 Backend (El Cerebro)
│   ├── pom.xml                   # Dependencias Maven
│   └── src/main/
│       ├── java/com/portfolio/docubrain/api/
│       │   ├── ApiApplication.java      # Punto de entrada Spring Boot
│       │   ├── ChatController.java      # REST Controller (endpoint /chat)
│       │   ├── ChatService.java         # Orquestador RAG (AiServices)
│       │   └── DocumentService.java     # Ingestión de PDF y embeddings
│       └── resources/
│           ├── application.properties   # Configuración (Ollama, puerto)
│           └── manual.pdf               # Documento fuente para RAG
│
├── web/                          # 💻 Frontend (La Cara)
│   ├── package.json              # Dependencias npm
│   └── src/
│       ├── app/
│       │   ├── layout.tsx        # Layout raíz con fuentes Geist
│       │   ├── page.tsx          # Página principal con glassmorphism
│       │   └── globals.css       # Estilos globales + Tailwind
│       └── components/
│           └── ChatBox.tsx       # Componente de chat interactivo
│
├── DocuBrain-project             # Notas del proyecto
└── manual.pdf                    # Copia del PDF fuente
```

---

## Componentes y Responsabilidades

### 🖥️ Frontend (`web/`)

| Archivo | Responsabilidad |
|---------|----------------|
| [`layout.tsx`](web/src/app/layout.tsx) | Layout raíz: carga fuentes Google (Geist), configura `<html>` y `<body>` |
| [`page.tsx`](web/src/app/page.tsx) | Página principal con título gradient, fondo radial, glassmorphism y `<ChatBox>` |
| [`ChatBox.tsx`](web/src/components/ChatBox.tsx) | Componente client-side: manejo de estado de mensajes, llamadas `fetch` al backend, animación de "escribiendo..." |

### ⚙️ Backend (`api/`)

| Clase | Responsabilidad |
|-------|----------------|
| [`ApiApplication.java`](api/src/main/java/com/portfolio/docubrain/api/ApiApplication.java) | Punto de entrada de Spring Boot + endpoint health-check (`/hello`) |
| [`ChatController.java`](api/src/main/java/com/portfolio/docubrain/api/ChatController.java) | REST controller: expone `GET /chat?message=...` con CORS habilitado para `localhost:3000` |
| [`ChatService.java`](api/src/main/java/com/portfolio/docubrain/api/ChatService.java) | Corazón del RAG: construye el `AgenteDocuBrain` con LangChain4j `AiServices`, combinando el LLM, ContentRetriever (top-3 chunks), y ChatMemory (10 mensajes) |
| [`DocumentService.java`](api/src/main/java/com/portfolio/docubrain/api/DocumentService.java) | Servicio de ingestión: al iniciar (`@PostConstruct`), lee el PDF, lo fragmenta (chunks de 300 chars, overlap 50), genera embeddings con AllMiniLmL6V2, y los almacena en un `InMemoryEmbeddingStore` |

---

## Flujo de Datos (Pipeline RAG)

### Fase 1: Ingestión (al iniciar el servidor)

```mermaid
flowchart LR
    A["📄 manual.pdf"] --> B["PDFBox Parser"]
    B --> C["Texto Extraído"]
    C --> D["Document Splitter\n(300 chars, 50 overlap)"]
    D --> E["Chunks de Texto"]
    E --> F["AllMiniLmL6V2\nEmbedding Model"]
    F --> G["Vectores Numéricos"]
    G --> H["InMemory\nEmbedding Store"]
```

### Fase 2: Consulta del usuario (en cada pregunta)

```mermaid
sequenceDiagram
    actor User as 👤 Usuario
    participant Web as 🌐 Next.js<br/>(ChatBox)
    participant API as ⚙️ Spring Boot<br/>(ChatController)
    participant Chat as 🤖 ChatService<br/>(AgenteDocuBrain)
    participant Ret as 🔍 ContentRetriever
    participant Store as 📚 EmbeddingStore
    participant LLM as 🧠 Ollama<br/>(Llama 3.2)

    User->>Web: Escribe pregunta
    Web->>API: GET /chat?message=...
    API->>Chat: chatWithAi(message)
    Chat->>Ret: Buscar contenido relevante
    Ret->>Store: Buscar top-3 chunks similares
    Store-->>Ret: 3 fragmentos relevantes
    Ret-->>Chat: Contexto del documento
    Chat->>LLM: Prompt + Contexto + Historial
    LLM-->>Chat: Respuesta generada
    Chat-->>API: Texto de respuesta
    API-->>Web: Response body (text/plain)
    Web-->>User: Muestra respuesta en burbuja
```

---

## Diagrama de Arquitectura General

```mermaid
graph TB
    subgraph "🖥️ Frontend - Next.js 15 (Puerto 3000)"
        direction TB
        Layout["layout.tsx\n(Geist Fonts + HTML)"]
        Page["page.tsx\n(Glassmorphism UI)"]
        ChatBox["ChatBox.tsx\n(Client Component)"]
        Layout --> Page
        Page --> ChatBox
    end

    subgraph "⚙️ Backend - Spring Boot 3.4 (Puerto 8080)"
        direction TB
        Controller["ChatController\n@RestController\nGET /chat"]
        Service["ChatService\n(AgenteDocuBrain)"]
        DocSvc["DocumentService\n@PostConstruct"]
        
        Controller --> Service
        Service --> DocSvc
    end

    subgraph "🧠 Capa de IA (LangChain4j)"
        direction TB
        AiSvc["AiServices Builder"]
        Memory["ChatMemory\n(10 mensajes)"]
        Retriever["ContentRetriever\n(Top 3 chunks)"]
        EmbModel["AllMiniLmL6V2\n(Embedding Model)"]
        EmbStore["InMemoryEmbeddingStore\n(Vector Store)"]
        Splitter["DocumentSplitter\n(300 chars / 50 overlap)"]
        Parser["PDFBox Parser"]
        
        AiSvc --> Memory
        AiSvc --> Retriever
        Retriever --> EmbStore
        Retriever --> EmbModel
        DocSvc --> Parser
        Parser --> Splitter
        Splitter --> EmbModel
        EmbModel --> EmbStore
    end

    subgraph "🏠 Infraestructura Local"
        Ollama["Ollama Server\n(localhost:11434)"]
        LLM["Llama 3.2\n(LLM Local)"]
        PDF["manual.pdf\n(Documento Fuente)"]
        
        Ollama --> LLM
    end

    ChatBox -->|"HTTP GET\n/chat?message="| Controller
    Service --> AiSvc
    AiSvc -->|"Prompt + Contexto"| Ollama
    DocSvc -->|"Lee al iniciar"| PDF

    style Layout fill:#1e1b4b,stroke:#6366f1,color:#e0e7ff
    style Page fill:#1e1b4b,stroke:#6366f1,color:#e0e7ff
    style ChatBox fill:#1e1b4b,stroke:#6366f1,color:#e0e7ff
    style Controller fill:#064e3b,stroke:#10b981,color:#d1fae5
    style Service fill:#064e3b,stroke:#10b981,color:#d1fae5
    style DocSvc fill:#064e3b,stroke:#10b981,color:#d1fae5
    style AiSvc fill:#4c1d95,stroke:#8b5cf6,color:#ede9fe
    style Memory fill:#4c1d95,stroke:#8b5cf6,color:#ede9fe
    style Retriever fill:#4c1d95,stroke:#8b5cf6,color:#ede9fe
    style EmbModel fill:#4c1d95,stroke:#8b5cf6,color:#ede9fe
    style EmbStore fill:#4c1d95,stroke:#8b5cf6,color:#ede9fe
    style Splitter fill:#4c1d95,stroke:#8b5cf6,color:#ede9fe
    style Parser fill:#4c1d95,stroke:#8b5cf6,color:#ede9fe
    style Ollama fill:#78350f,stroke:#f59e0b,color:#fef3c7
    style LLM fill:#78350f,stroke:#f59e0b,color:#fef3c7
    style PDF fill:#78350f,stroke:#f59e0b,color:#fef3c7
```

---

## Características Clave del Diseño

### ✅ Fortalezas
- **100% Local y Gratuito**: No depende de APIs externas pagadas (OpenAI, etc.) — usa Ollama con Llama 3.2 localmente
- **Patrón RAG Completo**: Implementa el pipeline completo de ingestión → embedding → retrieval → generación
- **Memoria Conversacional**: Mantiene contexto de hasta 10 mensajes previos gracias a `MessageWindowChatMemory`
- **UI Moderna**: Glassmorphism, gradientes, animaciones de "typing", diseño dark-mode elegante
- **Separación de Concerns**: Frontend y Backend completamente desacoplados (puertos diferentes, comunicación REST)

### ⚠️ Limitaciones Actuales
- **Sin persistencia**: El `InMemoryEmbeddingStore` se pierde al reiniciar el servidor
- **PDF estático**: Solo procesa un `manual.pdf` hardcodeado en `resources/`; no hay upload dinámico
- **Sin autenticación**: El endpoint `/chat` está completamente abierto
- **CORS limitado**: Solo permite `localhost:3000`
- **Sin streaming**: Las respuestas del LLM se envían completas, no en streaming
- **Endpoint GET para chat**: Idealmente debería ser POST para mensajes largos

---

## Cómo Ejecutar

1. **Prerrequisitos**: Java 21, Maven, Node.js, Ollama con `llama3.2` descargado
2. **Backend**: `cd api && mvn spring-boot:run` (puerto 8080)
3. **Frontend**: `cd web && npm run dev` (puerto 3000)
4. **Abrir**: `http://localhost:3000` y comenzar a chatear
