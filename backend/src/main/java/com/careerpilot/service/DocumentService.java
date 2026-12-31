package com.careerpilot.service;

import com.careerpilot.config.CareerPilotProperties;

import com.careerpilot.dto.DocumentResponse;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.apache.poi.ooxml.POIXMLException;
import org.apache.poi.openxml4j.exceptions.NotOfficeXmlFileException;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

@Service
public class DocumentService {
    private final CareerPilotProperties settings;

    // Main method to handle document extraction
    public DocumentService(CareerPilotProperties settings) { this.settings = settings; }

    public DocumentResponse extractText(MultipartFile file) {

        // Step 1: Validate empty file
        if (file == null || file.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uploaded file cannot be empty"
            );
        }

        // Step 2: Get original file name
        String fileName = file.getOriginalFilename();

        // Step 3: Validate file name
        if (fileName == null || fileName.isBlank() || fileName.length()>240 || fileName.contains("/") || fileName.contains("\\") || fileName.chars().anyMatch(Character::isISOControl)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid file name"
            );
        }

        // Step 4: Convert file name to lowercase
        String lowerCaseFileName =
                fileName.toLowerCase(Locale.ROOT);

        try (InputStream stream=file.getInputStream()) {
            String header=new String(stream.readNBytes(5),java.nio.charset.StandardCharsets.ISO_8859_1);
            if ((lowerCaseFileName.endsWith(".pdf") && !header.equals("%PDF-")) ||
                (lowerCaseFileName.endsWith(".docx") && !header.startsWith("PK"))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"File format does not match extension");
            }
            // Step 5: Process PDF document
            if (lowerCaseFileName.endsWith(".pdf")) {

                return extractPdfText(file);
            }

            // Step 6: Process DOCX document
            if (lowerCaseFileName.endsWith(".docx")) {

                return extractDocxText(file);
            }

            // Step 7: Reject unsupported files
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PDF and DOCX files are supported"
            );

        } catch (IOException | POIXMLException |
                 NotOfficeXmlFileException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read the uploaded document",
                    exception
            );
        }
    }

    // Extract text from PDF
    private DocumentResponse extractPdfText(
            MultipartFile file) throws IOException {

        try (PDDocument document =
                     Loader.loadPDF(file.getBytes())) {

            // Get total number of pages
            int totalPages = document.getNumberOfPages();

            // Validate page count
            if (totalPages > settings.maxPages()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Maximum " + settings.maxPages() + " PDF pages are allowed"
                );
            }

            // Create PDF text extractor
            PDFTextStripper textStripper =
                    new PDFTextStripper();

            textStripper.setSortByPosition(true);

            // Extract PDF content
            String extractedText =
                    textStripper.getText(document).strip();

            // Build common response
            return buildResponse(
                    file,
                    "PDF",
                    totalPages,
                    extractedText
            );
        }
    }

    // Extract text from DOCX
    private DocumentResponse extractDocxText(
            MultipartFile file) throws IOException {

        try (
                InputStream inputStream =
                        file.getInputStream();

                XWPFDocument document =
                        new XWPFDocument(inputStream);

                XWPFWordExtractor extractor =
                        new XWPFWordExtractor(document)
        ) {

            // Extract Word document content
            String extractedText =
                    extractor.getText().strip();

            // Build common response
            return buildResponse(
                    file,
                    "DOCX",
                    null,
                    extractedText
            );
        }
    }

    // Common method to validate and prepare response
    private DocumentResponse buildResponse(
            MultipartFile file,
            String fileType,
            Integer totalPages,
            String extractedText) {

        // Validate extracted content
        if (extractedText == null || extractedText.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No readable text found in the document"
            );
        }

        if(extractedText.length()>250000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Too much text in document");
        // Return final response
        return new DocumentResponse(
                file.getOriginalFilename(),
                fileType,
                file.getSize(),
                totalPages,
                extractedText.length(),
                extractedText
        );
    }
}