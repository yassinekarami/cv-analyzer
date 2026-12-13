package org.cvanalyzer.MCPServer.record;

/**
 * Represent the CV metadata and its content
 * @param filename
 * @param categorie
 */
public record CvMetadataAndContentRecord(
        String filename,
        String categorie,
        String content
) {

    /**
     * Add the content to the CvMetadataRecord
     * @param content the content to add
     * @return a CvMetadataRecord with the content
     */
    public CvMetadataAndContentRecord withContent(String content) {
        return new CvMetadataAndContentRecord(filename, categorie, content);
    }
}
