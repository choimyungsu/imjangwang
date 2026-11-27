package kr.salzip.imjangwang.util;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/**
 * 애플리케이션 시작/종료 훅. 커넥션 풀을 초기화하고 반납합니다.
 */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            AppConfig.init();
            sce.getServletContext().log("[imjangwang] 커넥션 풀 초기화 완료");
        } catch (RuntimeException e) {
            sce.getServletContext().log("[imjangwang] DB 초기화 실패: " + e.getMessage(), e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        try {
            AppConfig.shutdown();
            sce.getServletContext().log("[imjangwang] 커넥션 풀 종료");
        } catch (RuntimeException ignore) {
            // noop
        }
    }
}
