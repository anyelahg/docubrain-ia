package com.portfolio.docubrain.api;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    // 1. Creamos una interfaz que representa a tu "Agente Inteligente"
    interface AgenteDocuBrain {
        String hablar(String userMessage);
    }

    private final AgenteDocuBrain agente;

    public ChatService(ChatLanguageModel chatLanguageModel, DocumentService documentService) {
        
        // 2. El Retriever es quien va a "buscar" en la estantería vectorial
        ContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(documentService.getEmbeddingStore())
                .embeddingModel(documentService.getEmbeddingModel())
                .maxResults(3) // Trae los 3 párrafos más relevantes a la pregunta
                .build();

        // 🌟 3. ¡Aquí nace el RAG! 
        // Combinamos el modelo de chat con el recuperador de documentos y una memoria.
        this.agente = AiServices.builder(AgenteDocuBrain.class)
                .chatLanguageModel(chatLanguageModel)
                .chatMemory(MessageWindowChatMemory.withMaxMessages(10)) // Opcional: Le da memoria a la charla
                .contentRetriever(contentRetriever) // ¡Magia RAG inyectada!
                .build();
    }

    public String chatWithAi(String userMessage) {
        // Ahora el agente en lugar de inventar, primero busca en el PDF y luego responde
        return agente.hablar(userMessage); 
    }
}
