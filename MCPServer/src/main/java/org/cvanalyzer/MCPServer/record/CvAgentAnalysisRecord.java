package org.cvanalyzer.MCPServer.record;

/**
 * Record containing the result of the agent analysis
 * @param category the category being analyzed by the agent
 * @param score the score given by the agent
 * @param analysis the analysis detail
 */
public record CvAgentAnalysisRecord(
        String category,
        Integer score,
        String analysis
) {
}
