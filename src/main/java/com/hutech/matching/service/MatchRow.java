package com.hutech.matching.service;

/** Một dòng bảng tương hợp, đã tách khỏi entity để view không chạm lazy proxy. */
public class MatchRow {

    private final Long user1Id;
    private final String user1Name;
    private final Long user2Id;
    private final String user2Name;
    private final Long otherId;
    private final String otherName;
    private final double sklearn;
    private final double spacy;
    private final double bert;
    private final double percent;

    public MatchRow(Long user1Id, String user1Name, Long user2Id, String user2Name,
                    Long otherId, String otherName,
                    double sklearn, double spacy, double bert, double percent) {
        this.user1Id = user1Id;
        this.user1Name = user1Name;
        this.user2Id = user2Id;
        this.user2Name = user2Name;
        this.otherId = otherId;
        this.otherName = otherName;
        this.sklearn = sklearn;
        this.spacy = spacy;
        this.bert = bert;
        this.percent = percent;
    }

    public Long getUser1Id() { return user1Id; }
    public String getUser1Name() { return user1Name; }
    public Long getUser2Id() { return user2Id; }
    public String getUser2Name() { return user2Name; }
    public Long getOtherId() { return otherId; }
    public String getOtherName() { return otherName; }
    public double getSklearn() { return sklearn; }
    public double getSpacy() { return spacy; }
    public double getBert() { return bert; }
    public double getPercent() { return percent; }
}
