package dev.statstrack.security;

/** What a user may do inside an entity scope: fill its data, review submissions below it, or only read. */
public enum ScopeRole { REPORTER, REVIEWER, VIEWER }
