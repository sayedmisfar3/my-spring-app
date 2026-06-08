package com.clinic.config;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
public class LoggingAspect {

    private Logger getLogger(JoinPoint joinPoint) {
        return LogManager.getLogger(joinPoint.getTarget().getClass());
    }

    // Log all methods in controllers, services, and repositories
    @Around("execution(* com.clinic..*.*(..)) && " +
            "(within(@org.springframework.stereotype.Controller *) || " +
            "within(@org.springframework.web.bind.annotation.RestController *) || " +
            "within(@org.springframework.stereotype.Service *) || " +
            "within(@org.springframework.stereotype.Repository *))")
    public Object logAround(ProceedingJoinPoint joinPoint) throws Throwable {
        Logger logger = getLogger(joinPoint);
        String methodName = joinPoint.getSignature().toShortString();

        logger.info("▶ ENTERING: {} | Args: {}", methodName, Arrays.toString(joinPoint.getArgs()));

        long startTime = System.currentTimeMillis();
        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Throwable ex) {
            logger.error("✖ EXCEPTION in {}: {} - {}", methodName, ex.getClass().getSimpleName(), ex.getMessage());
            throw ex;
        }

        long duration = System.currentTimeMillis() - startTime;
        logger.info("◀ EXITING: {} | Duration: {}ms | Return: {}", methodName, duration, result);

        return result;
    }

    // Log authentication events
    @AfterReturning("execution(* com.clinic.config.CustomLoginSuccessHandler.onAuthenticationSuccess(..))")
    public void logLoginSuccess(JoinPoint joinPoint) {
        Logger logger = LogManager.getLogger(CustomLoginSuccessHandler.class);
        logger.info("✔ USER LOGIN SUCCESS - Authentication completed successfully");
    }

    @AfterThrowing(pointcut = "execution(* com.clinic..*.*(..))", throwing = "ex")
    public void logException(JoinPoint joinPoint, Throwable ex) {
        Logger logger = getLogger(joinPoint);
        logger.error("✖ UNHANDLED EXCEPTION in {}: {}", joinPoint.getSignature().toShortString(), ex.getMessage(), ex);
    }
}
