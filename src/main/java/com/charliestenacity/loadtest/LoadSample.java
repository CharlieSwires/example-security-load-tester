package com.charliestenacity.loadtest;

record LoadSample(long epochMillis, String endpoint, int status, long latencyMillis, String error) {
    boolean success() { return error == null && status >= 200 && status < 400; }
    boolean throttled() { return error == null && status == 429; }
    boolean transportFailure() { return error != null || status == 0; }
    boolean httpFailure() { return !success() && !throttled() && !transportFailure(); }
}

