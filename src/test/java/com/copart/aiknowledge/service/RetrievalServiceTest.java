
package com.copart.aiknowledge.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.embedding.EmbeddingModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RetrievalServiceTest {

    @Mock
    private KnowledgeBaseService knowledgeBaseService;

    @Mock
    private EmbeddingModel embeddingModel;

    @InjectMocks
    private RetrievalService retrievalService;

    @Test
    void shouldRetrieveRelevantLeavePolicy() {

        KnowledgeBaseService.DocumentChunk leaveDocument =
                new KnowledgeBaseService.DocumentChunk(
                        "Leave_Policy.txt",
                        "Eligible employees receive 24 working days of annual leave per calendar year."
                );

        KnowledgeBaseService.DocumentChunk expenseDocument =
                new KnowledgeBaseService.DocumentChunk(
                        "Expense_Policy.txt",
                        "Employees can claim approved business expenses."
                );

        when(knowledgeBaseService.getChunks()).thenReturn(
                List.of(leaveDocument, expenseDocument)
        );

        when(embeddingModel.embed("What is the annual leave entitlement?"))
                .thenReturn(new float[]{1, 0});

        when(embeddingModel.embed(List.of(
                leaveDocument.content(),
                expenseDocument.content()
        ))).thenReturn(List.of(
                new float[]{0.9f, 0.1f},
                new float[]{0, 1}
        ));

        List<KnowledgeBaseService.DocumentChunk> results =
                retrievalService.retrieve(
                        "What is the annual leave entitlement?"
                );

        assertFalse(results.isEmpty());
        assertEquals("Leave_Policy.txt", results.get(0).source());
    }

    @Test
    void shouldReturnEmptyForUnrelatedQuestion() {

        KnowledgeBaseService.DocumentChunk leaveDocument =
                new KnowledgeBaseService.DocumentChunk(
                        "Leave_Policy.txt",
                        "Employees receive annual leave."
                );

        when(knowledgeBaseService.getChunks()).thenReturn(
                List.of(leaveDocument)
        );

        when(embeddingModel.embed("What is the population of Mars?"))
                .thenReturn(new float[]{0, 1});

        when(embeddingModel.embed(List.of(leaveDocument.content())))
                .thenReturn(List.of(new float[]{1, 0}));

        List<KnowledgeBaseService.DocumentChunk> results =
                retrievalService.retrieve(
                        "What is the population of Mars?"
                );

        assertTrue(results.isEmpty());
    }

    @Test
    void shouldNotRetrieveUnrelatedEmployeeCountInformation() {

        KnowledgeBaseService.DocumentChunk wfhDocument =
                new KnowledgeBaseService.DocumentChunk(
                        "Work_From_Home_Policy.txt",
                        "Employees must remain reachable through approved company communication channels."
                );

        when(knowledgeBaseService.getChunks()).thenReturn(
                List.of(wfhDocument)
        );

        when(embeddingModel.embed(
                "How many employees does the company have?"
        )).thenReturn(new float[]{1, 0});

        when(embeddingModel.embed(List.of(wfhDocument.content())))
                .thenReturn(List.of(new float[]{0.9f, 0.1f}));

        List<KnowledgeBaseService.DocumentChunk> results =
                retrievalService.retrieve(
                        "How many employees does the company have?"
                );

        assertTrue(results.isEmpty());
    }
}
