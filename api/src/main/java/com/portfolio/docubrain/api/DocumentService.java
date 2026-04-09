package com.portfolio.docubrain.api;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.net.URISyntaxException;

import static dev.langchain4j.data.document.loader.FileSystemDocumentLoader.loadDocument;

@Service
public class DocumentService {

    private EmbeddingStore<TextSegment> embeddingStore;
    private EmbeddingModel embeddingModel;

    @PostConstruct
    public void init() {
        System.out.println("📚 [DocuBrain] Despertando al Bibliotecario...");

        // 1. Iniciamos nuestro modelo local de Embeddings (El Traductor matemático)
        embeddingModel = new AllMiniLmL6V2EmbeddingModel();
        
        // 2. Creamos la "Estantería Mágica" en la memoria RAM
        embeddingStore = new InMemoryEmbeddingStore<>();
        
        // 3. Buscamos el archivo "manual.pdf" en nuestros recursos
        try {
            URL resource = getClass().getClassLoader().getResource("manual.pdf");
            if (resource == null) {
                System.out.println("⚠️ [DocuBrain] No se encontró manual.pdf. El Bibliotecario no tiene qué leer.");
                return;
            }
            Path documentPath = Paths.get(resource.toURI());
            
            // 4. Extraemos el texto del PDF usando PDFBox
            System.out.println("📄 [DocuBrain] Leyendo el PDF...");
            DocumentParser documentParser = new ApachePdfBoxDocumentParser();
            Document document = loadDocument(documentPath, documentParser);
            
            // 5. El Ingestor es el asistente que corta el libro en párrafos, 
            // los traduce a números y los guarda en el estante.
            EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                    .documentSplitter(DocumentSplitters.recursive(300, 50)) // Cortamos texto en pedazos pequeños
                    .embeddingModel(embeddingModel) // Pasamos los pedazos a números
                    .embeddingStore(embeddingStore) // Guardamos todo en la base de datos
                    .build();
                    
            ingestor.ingest(document);
            System.out.println("✅ [DocuBrain] ¡El Bibliotecario ha leído y memorizado el archivo con éxito!");
            
        } catch (URISyntaxException e) {
            System.out.println("❌ [DocuBrain] Hubo un error buscando el archivo.");
            e.printStackTrace();
        }
    }

    public EmbeddingStore<TextSegment> getEmbeddingStore() {
        return embeddingStore;
    }

    public EmbeddingModel getEmbeddingModel() {
        return embeddingModel;
    }
}
