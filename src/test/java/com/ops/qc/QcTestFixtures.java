package com.ops.qc;

public class QcTestFixtures {
    static QcRule rule(QcRule.RuleType type, String phrase) {
        QcRule rule = new QcRule();
        rule.setType(type);
        rule.setPhrase(phrase);
        rule.setEnabled(true);
        return rule;
    }
}
