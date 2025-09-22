package common.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebInitParam;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

@WebServlet(
    description = "사용자가 웹에서 *.go 을 했을 경우 이 서블릿이 응답을 해주도록 한다.",
    urlPatterns = { "*.go" },
    initParams = {
        @WebInitParam(name = "propertyConfig", value = "C:/Users/user/git/LittleBooks/LittleBooks/src/main/webapp/WEB-INF/Command.properties", description = "*.go 에 대한 클래스의 매핑파일")
    }
)
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024 * 2,  // 2MB 메모리 임계값
    maxFileSize = 1024 * 1024 * 10,       // 최대 10MB 파일 크기
    maxRequestSize = 1024 * 1024 * 50     // 최대 50MB 요청 크기
)
public class FrontController extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private Map<String, Object> cmdMap = new HashMap<>();

    public void init(ServletConfig config) throws ServletException {
        FileInputStream fis = null;
        String props = config.getInitParameter("propertyConfig");

        try {
            fis = new FileInputStream(props);
            Properties pr = new Properties();
            pr.load(fis);

            Enumeration<Object> en = pr.keys();

            while (en.hasMoreElements()) {
                String key = (String) en.nextElement();
                String className = pr.getProperty(key);

                if (className != null) {
                    className = className.trim();
                    Class<?> cls = Class.forName(className);
                    Constructor<?> constrt = cls.getDeclaredConstructor();
                    Object obj = constrt.newInstance();
                    cmdMap.put(key, obj);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String uri = request.getRequestURI();
        String key = uri.substring(request.getContextPath().length());

        AbstractController action = (AbstractController) cmdMap.get(key);

        if (action == null) {
            System.out.println(">>> " + key + " 은 URI 패턴에 매핑된 클래스는 없습니다. <<<");
        } else {
            try {
                action.execute(request, response);
                boolean bool = action.isRedirect();
                String viewPage = action.getViewPage();

                if (!bool) {
                    if (viewPage != null) {
                        RequestDispatcher dispatcher = request.getRequestDispatcher(viewPage);
                        dispatcher.forward(request, response);
                    }
                } else {
                    if (viewPage != null) {
                        response.sendRedirect(viewPage);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
}
