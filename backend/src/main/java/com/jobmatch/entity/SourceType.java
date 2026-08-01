package com.jobmatch.entity;

/**
 * How resume/job text was ingested.
 * PDF is extracted once at upload; matching always runs on normalized skill sets.
 */
public enum SourceType {
    TEXT,
    PDF
}
