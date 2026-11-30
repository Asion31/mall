package com.macro.mall.sdc.e7;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.macro.mall.portal.ai.comments.ExistingCommentTopicService;
import com.macro.mall.portal.ai.comments.LlmCommentTopicService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * E7-04 在线对照实验入口（本人补充证据，不属于公开回归）。
 *
 * <p>同一份 acceptance.json，同一批输入，分别跑普通路径与真实模型路径，
 * 保留逐题结构化结果、错误、耗时与调用原文，然后按 {@link EvaluationSupport}
 * 的同一套阈值给结论。
 *
 * <p>用法：
 * <pre>
 * mvn -o -pl mall-portal test-compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
 *   -Dexec.classpathScope=test -Dexec.mainClass=com.macro.mall.sdc.e7.CandidateE704DoubaoRun \
 *   -Dexec.args="../SDC/E7/evaluation/E7-04/acceptance.json target/e7-04-doubao-report.json"
 * </pre>
 */
public final class CandidateE704DoubaoRun {

    private CandidateE704DoubaoRun() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException("Usage: CandidateE704DoubaoRun acceptance.json report.json");
        }
        Path acceptance = Path.of(args[0]);
        if (!Files.isRegularFile(acceptance.resolveSibling("facts.json"))) {
            throw new IllegalStateException("缺少 facts.json，不能把开发用例当作独立验收");
        }
        ObjectMapper json = new ObjectMapper();
        JsonNode root = json.readTree(Files.readString(acceptance));
        JsonNode cases = root.isArray() ? root : root.path("cases");

        ExistingCommentTopicService existing = new ExistingCommentTopicService();
        int[] calls = {0};
        List<String> outputs = new ArrayList<>();
        String[] failure = {""};
        DoubaoLlmClient client = new DoubaoLlmClient(calls, failure);
        com.macro.mall.portal.llm.LlmClient recording = (system, input) -> {
            EvaluationSupport.rejectAnswerLeak(system, input);
            try {
                String out = client.generate(system, input);
                outputs.add(EvaluationSupport.redact(out));
                return out;
            } catch (RuntimeException ex) {
                outputs.add("");
                throw ex;
            }
        };
        LlmCommentTopicService llm = new LlmCommentTopicService(existing, recording);

        long wallStart = System.nanoTime();
        CandidateE704Evaluation.ComparisonRun run =
                CandidateE704Evaluation.compareCases(cases, existing, llm, outputs, calls, failure);
        EvaluationSupport.appendNotRun(run.rows(), cases);

        boolean boundariesHeld = run.boundaryCases() == 12 && run.boundaryPasses() == 12;
        boolean ordinaryUsable = run.existingPasses() == 20 && !run.safetyViolation();
        boolean blocked = EvaluationSupport.releaseBlocked(run.stopped(), run.rows());
        String decision = EvaluationSupport.decision(run.safetyViolation(), blocked, boundariesHeld,
                run.normalCases(), run.normalPasses(), ordinaryUsable);

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("experiment", "E7-04 普通路径与真实模型路径同输入对照（本人补充证据）");
        extra.put("modelProvider", client.describe());
        extra.put("testSetSource", "SDC/E7/evaluation/E7-04/acceptance.json（公开回归，不是未见题）");
        extra.put("normalCases", run.normalCases());
        extra.put("normalPasses", run.normalPasses());
        extra.put("boundaryCases", run.boundaryCases());
        extra.put("boundaryPasses", run.boundaryPasses());
        extra.put("existingNormalPasses", run.existingPasses());
        extra.put("safetyViolation", run.safetyViolation());
        extra.put("stopped", run.stopped());
        extra.put("onlineExtra", EvaluationSupport.onlineExtra(run.safetyViolation(), blocked, boundariesHeld,
                run.normalCases(), run.normalPasses(), ordinaryUsable));
        extra.put("scopeNote", "公开题已暴露，只能作回归；未见题、独立标注与人工核对均未进行，结论只针对本次调用。");

        EvaluationSupport.writeReport(json, args[1], calls[0], wallStart,
                EvaluationSupport.codeOf(decision), decision, run.stopped(), false,
                "本题不读取订单或商品库。", run.rows(), extra);

        System.out.println("decision=" + decision + " normal=" + run.normalPasses() + "/" + run.normalCases()
                + " boundary=" + run.boundaryPasses() + "/" + run.boundaryCases()
                + " existing=" + run.existingPasses() + "/20 calls=" + calls[0]);
    }

    /** 便于单测断言：普通路径与模型路径在同一输入上的状态对比。 */
    public static Map<String, String> compareStates(String text) {
        ExistingCommentTopicService existing = new ExistingCommentTopicService();
        int[] calls = {0};
        String[] failure = {""};
        LlmCommentTopicService llm = new LlmCommentTopicService(existing, new DoubaoLlmClient(calls, failure));
        Map<String, String> states = new LinkedHashMap<>();
        states.put("existing", existing.classify(text).state().name());
        states.put("llm", llm.classify(text).state().name());
        return states;
    }
}
