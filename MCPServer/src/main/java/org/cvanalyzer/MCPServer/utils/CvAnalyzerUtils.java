package org.cvanalyzer.MCPServer.utils;

import org.cvanalyzer.MCPServer.constant.CategoriesEnum;
import org.cvanalyzer.MCPServer.record.CvMatchingResponseRecord;
import org.springframework.ai.document.Document;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Utils class for CvAnalyzer
 */
public class CvAnalyzerUtils {

    /**
     * method to extract metadata from documents
     * @param documents list of documents to extract metadata from
     * @return set of map containing metadata
     */
    public static Set<Map<String, Object>> extractMetaData(List<Document> documents) {
        return documents.stream()
                .map(Document::getMetadata)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * extract filename for a set of metadatas
     * @param metadatas set of metadata
     * @return a list of filenames
     */
    public static List<String> extractFilesNameFromMetadatas(Set<Map<String, Object>> metadatas) {
        return metadatas.stream()
                .map(metadata -> (String) metadata.get("filename"))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }


    public static Map<String, Set<String>> extractFileNameAndCategoriesFromMetadatas(Set<Map<String, Object>> metadatas) {

        Map<String, Set<String>> result = new HashMap<>();

        for (Map<String, Object> metadata : metadatas) {
            String filename = (String) metadata.get("filename");
            String category = (String) metadata.get("categorie");

            result.computeIfAbsent(filename, key -> new HashSet<>()).add(category);
        }

        return result;
    }


    /**
     * apply the coefficient
     * @param category the category from which the coefficient will be got
     * @param score the score for which the coefficient will be applied
     * @return the category's coefficient multiply by the score
     */
    public static Float applyCoefficient(String category, Integer score) {
        CategoriesEnum cat = CategoriesEnum.fromValue(category);
        return Float.parseFloat(cat.getCoefficient()) * score;
    }
}
