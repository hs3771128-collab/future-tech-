package com.futuretech.shared.infrastructure.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Parameter;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Aspect
@Component
public class ProcedureLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger("PROCEDURE");

    @Around("@annotation(org.springframework.data.jpa.repository.query.Procedure) || @annotation(jakarta.persistence.NamedStoredProcedureQuery)")
    public Object logProcedureCall(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        String procName = signature.getMethod().getAnnotation(
                org.springframework.data.jpa.repository.query.Procedure.class
        ).value();

        Parameter[] params = signature.getMethod().getParameters();
        Object[] args = pjp.getArgs();

        String inArgs = IntStream.range(0, params.length)
                .filter(i -> !args[i].getClass().isArray())
                .mapToObj(i -> params[i].getAnnotation(
                        org.springframework.data.repository.query.Param.class
                ).value() + "=" + args[i])
                .collect(Collectors.joining(", "));

        log.info("→ {} ({})", procName, inArgs);

        long start = System.currentTimeMillis();
        Object result = pjp.proceed();
        long elapsed = System.currentTimeMillis() - start;

        String outArgs = IntStream.range(0, params.length)
                .filter(i -> args[i].getClass().isArray())
                .mapToObj(i -> {
                    String name = params[i].getAnnotation(
                            org.springframework.data.repository.query.Param.class
                    ).value();
                    Object val = args[i] instanceof Object[] arr && arr.length > 0 ? arr[0] : args[i];
                    return name + "=" + val;
                })
                .collect(Collectors.joining(", "));

        log.info("← {} ({}) [{}ms]", procName, outArgs, elapsed);

        return result;
    }
}
