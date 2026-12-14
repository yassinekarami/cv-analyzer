package org.cvanalyzer.MCPServer.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.cvanalyzer.MCPServer.record.*;
import org.cvanalyzer.MCPServer.repository.CvMapper;
import org.cvanalyzer.MCPServer.service.AnalyseService;
import org.cvanalyzer.MCPServer.utils.CvAnalyzerUtils;
import org.cvanalyzer.MCPServer.utils.Prompts;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.SelectionPolicy;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.ModelGraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.agent.graph.builtins.ToolCallLoop;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Slf4j
public class CvAnalysisServiceImpl implements AnalyseService {

    /**
     * pgVectoreStore
     */
    private final PgVectorStore pgVectorStore;
    /**
     * object mapper
     */
    private final ObjectMapper objectMapper;
    /**
     * chat client used for calling the llm
     */
    private final ChatClient chatClient;

    /**
     * chat model used by the chatClietn
     */
    private final ChatModel chatModel;

    /**
     * mapper for cv
     */
    private final CvMapper cvMapper;

    /**
     * constructor
     * @param pgVectorStore pgvectoreStore
     * @param ojectMapper objectMapper
     * @param chatClient the chatClient
     * @param chatModel the chatModel
     * @param cvMapper the cvMapper
     */
    public CvAnalysisServiceImpl(@Qualifier("vector_store") PgVectorStore pgVectorStore,
                                 ObjectMapper ojectMapper, ChatClient chatClient, ChatModel chatModel, CvMapper cvMapper) {
        this.pgVectorStore = pgVectorStore;
        this.objectMapper = ojectMapper;
        this.chatClient = chatClient;
        this.chatModel = chatModel;
        this.cvMapper = cvMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CvRecord analyzeAndIndex(String text, String filename) throws JsonProcessingException {


        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("CV text cannot be empty");
        }

        CvRecord cv = chatClient
                .prompt(Prompts.CONVERT_CV_PDF_INTO_JSON)
                .call()
                .entity(CvRecord.class);

        if (cv == null) {
            throw new IllegalStateException("CV analysis returned an empty result");
        }

        pgVectorStore.add(convertCvDtoToDocument(cv, filename));

        log.info("CV successfully analyzed and indexed: {}", filename);

        return cv;
    }

    private List<Document> convertCvDtoToDocument(CvRecord cvDto, String filename) throws JsonProcessingException {
        List<Document> docs = new ArrayList<>();
        docs.add(new Document(objectMapper.writeValueAsString(cvDto.profile()), Map.of("filename", filename, "categorie", "profile")));
        docs.add(new Document(objectMapper.writeValueAsString(cvDto.experience()), Map.of("filename", filename, "categorie", "experience")));
        docs.add(new Document(objectMapper.writeValueAsString(cvDto.skills()), Map.of("filename", filename, "categorie", "skills")));
        docs.add(new Document(objectMapper.writeValueAsString(cvDto.publications()), Map.of("filename", filename, "categorie", "publications")));
        docs.add(new Document(objectMapper.writeValueAsString(cvDto.talks()), Map.of("filename", filename, "categorie", "talks")));
        docs.add(new Document(objectMapper.writeValueAsString(cvDto.certifications()), Map.of("filename", filename, "categorie", "certifications")));
        docs.add(new Document(objectMapper.writeValueAsString(cvDto.other()), Map.of("filename", filename, "categorie", "other")));
        return docs;

    }

    /**
     * Builds an HR evaluation agent for a specific CV category.
     *
     * @param evaluationGraph the graph defining the agent execution flow
     * @param categorie the CV category to evaluate (e.g. skills, experience, education)
     * @param content the extracted CV content in JSON format
     * @return the configured evaluation agent
     */
    private Node<String, CvAgentAnalysisRecord> buildNode(Graph<String, CvAgentAnalysisRecord> evaluationGraph, String categorie, String content) {
        Agent<String, CvAgentAnalysisRecord>  agent = ModelGraphAgent.builder(evaluationGraph, chatModel)
                .instructions(String.format(Prompts.AGENT_EVALUATION_PROMPT, content, categorie, categorie))
                .build();

        return AgentNodes.subAgent(categorie, agent);
    }
    private void test() {

        // Création du graphe qui définit la boucle d'exécution des outils.
        // Il accepte une entrée de type String et retourne une sortie de type String.
        Graph<String, String> evaluationGraph = ToolCallLoop.builder().inputType(String.class).outputType(String.class).build();

        // Création de l'agent à partir du graphe et du client LLM.
        // Les instructions définissent le comportement de l'agent.
        Agent<String, String> profileEvaluationAgent = ModelGraphAgent.builder(evaluationGraph, chatModel)
                .instructions("")
                .build();

        Agent<String, String> experienceEvaluationAgent = ModelGraphAgent.builder(evaluationGraph, chatModel)
                .instructions("")
                .build();

        // Création d'un nœud représentant un sous-agent.
        // Le nom "forecast" identifie le sous-agent.
        // L'agent créé précédemment est utilisé pour exécuter cette tâche.
        Node<String, String> profileSubagent = AgentNodes.subAgent("profile", profileEvaluationAgent);
        Node<String, String> experienceSubAgent = AgentNodes.subAgent("experience", experienceEvaluationAgent);

        AgentNodes.parallel("toto", List.of(profileSubagent, experienceSubAgent), SelectionPolicy.all());
    }
    @Override
    public List<CvMatchingResponseRecord> findSimilarCv(String query) {
        List<Document> similarCvs = this.findCvBySimilarity(query, 100);

        Set<Map<String, Object>> metadatas = CvAnalyzerUtils.extractMetaData(similarCvs);
        List<String> filesName = CvAnalyzerUtils.extractFilesNameFromMetadatas(metadatas);
//        Map<String, Set<String>> filenameCategoriesMap = CvAnalyzerUtils.extractFileNameAndCategoriesFromMetadatas(metadatas);
        List<EmbeddedCvRecord> embeddedCvRecords = cvMapper.findByFilename(filesName);

        // Création du graphe qui définit la boucle d'exécution des outils.
        // Il accepte une entrée de type String et retourne une sortie de type String.
        // Graph used by each evaluation agent
        // Graph used by each evaluation agent
        Graph<String, CvAgentAnalysisRecord> evaluationGraph = ToolCallLoop.builder()
                .inputType(String.class)
                .outputType(CvAgentAnalysisRecord.class)
                .build();

        // Build evaluation nodes
        List<Node<String, CvAgentAnalysisRecord>> nodes = buildNodes(evaluationGraph, embeddedCvRecords);

        // Create parallel evaluation node
        Node<String, List<CvAgentAnalysisRecord>> parallelNode = AgentNodes.parallel(
                "evaluation",
                nodes,
                SelectionPolicy.all()
        );

        // Build the main graph
        Graph<String, List<CvAgentAnalysisRecord>> mainGraph = Graph.sequence(parallelNode).build();

        // Create the main agent
        Agent<String, List<CvAgentAnalysisRecord>> evaluationAgent = GraphAgent.builder(mainGraph).build();

        // Execute all evaluations
        List<CvAgentAnalysisRecord> results = evaluationAgent.result("").output();

        float result = computeScore(results);

        return buildCvMatchingResponse(embeddedCvRecords);
    }


    private float computeScore(List<CvAgentAnalysisRecord> analysis) {
        float result = 0.0f;
        for (CvAgentAnalysisRecord a : analysis) {
            result = result + CvAnalyzerUtils.applyCoefficient(a.category(), a.score());
        }
        return result / analysis.size();
    }

    private List<Node<String, CvAgentAnalysisRecord>> buildNodes(Graph<String, CvAgentAnalysisRecord> evaluationGraph, List<EmbeddedCvRecord> embeddedCvRecords) {
        List<Node<String, CvAgentAnalysisRecord>> nodes = new ArrayList<>();
        embeddedCvRecords.forEach(rec -> {
            try {
                CvMetadataAndContentRecord metadataRecord = objectMapper.readValue(rec.metadata(), CvMetadataAndContentRecord.class).withContent(rec.content());
                nodes.add(buildNode(evaluationGraph, metadataRecord.categorie(), metadataRecord.content()));

            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        });
        return nodes;
    }

    private List<CvMatchingResponseRecord> buildCvMatchingResponse(List<EmbeddedCvRecord> embeddedCvRecords) {
        List<CvMatchingResponseRecord> result = new ArrayList<>();
        embeddedCvRecords.forEach(rec -> {

            try {
                CvMetadataAndContentRecord metadataRecord = objectMapper.readValue(rec.metadata(), CvMetadataAndContentRecord.class).withContent(rec.content());
                CvMatchingResponseRecord cv = objectMapper.readValue(rec.content(), CvMatchingResponseRecord.class).withFilename(rec.filename());
                result.add(cv);
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        });
        return result;
    }
    /**
     * {@inheritDoc}
     */
    @Override
    public List<Document> findCvBySimilarity(String query, int topK) {
        return this.pgVectorStore
                .similaritySearch(SearchRequest.builder().query(query)
                        .topK(topK).build());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Document> findCvBySimilarityAndMetadata(String query, Filter.Expression expression, int topK) {
        return this.pgVectorStore
                .similaritySearch(SearchRequest.builder().query(query)
                        .similarityThreshold(0.5)
                        .filterExpression(expression)
                        .topK(topK).build());
    }
}
