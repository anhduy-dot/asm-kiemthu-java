# Code AI viết lần đầu vs code cuối (trích đúng đoạn đã sửa)

## 1. ProductsPage – đọc tên sản phẩm
```java
// AI viết lần đầu
public List<String> names() {
    return driver.findElements(ROWS).stream().map(r -> r.findElements(By.tagName("td")))
            .filter(td -> td.size() > 6).map(td -> td.get(1).getText().trim()).toList();
}
```
```java
// Code cuối – ô tên chứa cả ảnh / biểu tượng (chữ "inventory_2" của Material Symbols)
private static String nameIn(WebElement nameCell) {
    return nameCell.findElement(By.cssSelector("span.font-medium")).getText().trim();
}
public List<String> names() {
    return driver.findElements(ROWS).stream().map(r -> r.findElements(By.tagName("td")))
            .filter(td -> td.size() > 6).map(td -> nameIn(td.get(1))).toList();
}
```

## 2. BasePage – chờ chuyển trang sau khi submit
```java
// AI viết lần đầu
protected void submitAndWait(WebElement button) {
    WebElement html = driver.findElement(By.tagName("html"));
    button.click();
    wait.until(ExpectedConditions.stalenessOf(html));
    wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
}
```
```java
// Code cuối
protected static ExpectedCondition<Boolean> replaced(WebElement oldPage) {
    return d -> {
        try { oldPage.isEnabled(); return false; }
        catch (StaleElementReferenceException e) { return true; }
        catch (WebDriverException e) {
            if (String.valueOf(e.getMessage()).contains("does not belong to the document")) return true;
            throw e;
        }
    };
}
protected void submitAndWait(WebElement button) {
    WebElement html = driver.findElement(By.tagName("html"));
    button.click();
    wait.until(replaced(html));
    wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
}
```

## 3–4. DriverFactory – tùy chọn Chrome
```java
// AI viết lần đầu
o.addArguments("--disable-features=PasswordLeakDetection", "--no-first-run", "--no-default-browser-check",
        "--disable-search-engine-choice-screen", "--lang=vi");
if (UiConfig.headless())
    o.addArguments("--headless=new", "--window-size=1366,900", "--no-sandbox", "--disable-dev-shm-usage");
```
```java
// Code cuối
o.addArguments("--disable-features=PasswordLeakDetection", "--no-first-run", "--no-default-browser-check",
        "--disable-search-engine-choice-screen", "--lang=vi",
        "--force-prefers-reduced-motion");   // tắt hiệu ứng mờ/nổi của ui-effects.css → getText() không trả rỗng
if (UiConfig.headless()) {
    o.addArguments("--headless=new", "--window-size=1366,900");
    if (System.getProperty("os.name", "").toLowerCase().contains("linux")) // chỉ runner Linux cần
        o.addArguments("--no-sandbox", "--disable-dev-shm-usage");
}
```

## 5. Evidence – tên ảnh và ảnh lúc FAIL
```java
// AI viết lần đầu
String name = r.getMethod().getMethodName() + "_" + String.format("%02d", shots.size() + 1) + ".png";
// BaseUiTest.closeBrowser():  Evidence.shot(d, "Màn hình lúc test FAIL: " + d.getCurrentUrl());
```
```java
// Code cuối
String name = r.getTestClass().getRealClass().getSimpleName() + "_" + r.getMethod().getMethodName()
        + "_" + String.format("%02d", shots.size() + 1) + ".png";
// BaseUiTest.closeBrowser():  Evidence.shot(d, "Màn hình lúc test FAIL: " + d.getCurrentUrl(), result);
```

## 6. CategoryCrudUiTest – phụ thuộc khi chạy nhóm smoke
```java
// AI viết lần đầu
@Test(groups = { "smoke", "regression" }, dependsOnMethods = "update", ...)
public void delete() { ... page.delete(renamed) ... }
```
```java
// Code cuối
@Test(groups = { "smoke", "regression" }, dependsOnMethods = { "create", "update" }, ignoreMissingDependencies = true, ...)
public void delete() {
    String target = page.names().contains(renamed) ? renamed : name;
    ...
}
```

## 7. AuthServletTest – TC-AUTH-05
```java
// AI viết lần đầu – giả định server không truy vấn khi tên rỗng
FakeHttp h = login("", "");
assertLoginRejected(h);
verify(dao.user, never()).findByUsername("");
```
```java
// Code cuối – kết quả chạy cho thấy AuthServiceImpl vẫn gọi findByUsername(""); kết quả nghiệp vụ vẫn đúng
assertLoginRejected(login("", ""));
```

## 8. CategoryDbTest – TC-CAT-06
```java
// AI viết lần đầu
assertEquals("Tên danh mục đã tồn tại", post("categoryName", "THỜI TRANG NAM NỮ").flashError());
assertEquals(5, dao.findAll().size());
```
```java
// Code cuối – không phụ thuộc thứ tự chạy các test trong lớp
int before = dao.findAll().size();
assertEquals("Tên danh mục đã tồn tại", post("categoryName", "THỜI TRANG NAM NỮ").flashError());
assertEquals(before, dao.findAll().size(), "không thêm bản ghi trùng");
```

## 10–11. pom.xml
```xml
<!-- AI viết lần đầu -->
<dependency><groupId>org.junit.jupiter</groupId><artifactId>junit-jupiter</artifactId><version>${junit.version}</version><scope>test</scope></dependency>
```
```xml
<!-- Code cuối -->
<dependencyManagement><dependencies>
    <dependency><groupId>org.junit</groupId><artifactId>junit-bom</artifactId><version>${junit.version}</version><type>pom</type><scope>import</scope></dependency>
    <dependency><groupId>net.bytebuddy</groupId><artifactId>byte-buddy</artifactId><version>1.17.7</version></dependency>
</dependencies></dependencyManagement>
...
<dependency><groupId>org.junit.jupiter</groupId><artifactId>junit-jupiter</artifactId><scope>test</scope></dependency>
<dependency><groupId>org.junit.platform</groupId><artifactId>junit-platform-launcher</artifactId><scope>test</scope></dependency>
```
