package com.hackathon.dbess.model;

import com.hackathon.dbess.model.enums.NewsSentiment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrmNote {
    private String noteId;
    private String counterpartyId;
    private LocalDateTime timestamp;
    private String author;
    private String text;
    private NewsSentiment sentiment;
}
