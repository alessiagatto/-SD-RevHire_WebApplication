package com.RevHire.service.impl;

import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.openjdk.jmh.annotations.*;

import java.util.concurrent.TimeUnit;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;

/**
 * Generato con JU2JMH (--ju-runner-benchmark) da JobServiceImplTest e ripulito a mano:
 * tenuti solo i test su ricerca job e ordinamento dei job di un employer.
 * Aggiunto un controllo nel @Setup, perche' il launcher di JUnit non segnala nulla
 * se il test fallisce.
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 3, time = 2)
@Measurement(iterations = 5, time = 2)
@Fork(value = 2, jvmArgsAppend = "-XX:+EnableDynamicAgentLoading")
@State(Scope.Thread)
public class JobServiceImplTest_JU5Benchmark {

    private static final String TEST_CLASS = "com.RevHire.service.impl.JobServiceImplTest";
    private static final String[] TESTS = {
            "searchJobsPassesFiltersAndMapsDtos",
            "sortedBranchesNameRecentDefault"
    };

    private final Launcher launcher = LauncherFactory.create();

    @Setup(Level.Trial)
    public void checkTestsPass() {
        for (String method : TESTS) {
            LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                    .selectors(selectMethod(TEST_CLASS, method)).build();
            SummaryGeneratingListener listener = new SummaryGeneratingListener();
            launcher.execute(request, listener);
            if (listener.getSummary().getTestsSucceededCount() != 1) {
                throw new IllegalStateException("Il test " + method + " non e' passato: "
                        + listener.getSummary().getFailures());
            }
        }
    }

    private void runBenchmark(String methodName) {
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectMethod(TEST_CLASS, methodName)).build();
        this.launcher.execute(request);
    }

    @Benchmark
    public void benchmark_searchJobsPassesFiltersAndMapsDtos() {
        this.runBenchmark("searchJobsPassesFiltersAndMapsDtos");
    }

    @Benchmark
    public void benchmark_sortedBranchesNameRecentDefault() {
        this.runBenchmark("sortedBranchesNameRecentDefault");
    }
}
