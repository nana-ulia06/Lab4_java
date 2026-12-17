package com.university;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.fail;

class DeployGateTest {

    @Test
    void shouldBlockDeploymentWhenTestsFail() {
        fail("ЛР №8: проверка блокировки развертывания");
    }
}