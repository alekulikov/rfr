package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class RegisterPage {

  public static final String URL = TestConfig.authUrl() + "/register";

  private final Page page;
  private final Locator usernameInput;
  private final Locator passwordInput;
  private final Locator passwordSubmitInput;
  private final Locator signUpButton;
  private final Locator congratulation;
  private final Locator signInLink;

  public RegisterPage(Page page) {
    this.page = page;
    this.usernameInput = page.getByRole(
        AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName("Username").setExact(true));
    this.passwordInput = page.getByPlaceholder("Type your password");
    this.passwordSubmitInput = page.getByPlaceholder("Repeat your password");
    this.signUpButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign up").setExact(true));
    this.congratulation = page.getByText("Congratulations! You've registered!");
    this.signInLink = page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Sign in").setExact(true));
  }

  @Step("Открыть страницу регистрации")
  public RegisterPage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Ввести имя пользователя {username}")
  public RegisterPage setUsername(String username) {
    usernameInput.fill(username);
    return this;
  }

  @Step("Ввести пароль")
  public RegisterPage setPassword(String password) {
    passwordInput.fill(password);
    return this;
  }

  @Step("Повторить пароль")
  public RegisterPage setPasswordSubmit(String password) {
    passwordSubmitInput.fill(password);
    return this;
  }

  @Step("Заполнить форму регистрации для пользователя {username}")
  public RegisterPage fillRegistrationForm(String username, String password) {
    return setUsername(username)
        .setPassword(password)
        .setPasswordSubmit(password);
  }

  @Step("Нажать «Sign up»")
  public RegisterPage submit() {
    signUpButton.click();
    return this;
  }

  @Step("Проверить, что регистрация прошла успешно")
  public RegisterPage checkThatRegistrationSucceeded() {
    assertThat(congratulation).isVisible();
    assertThat(signInLink).isVisible();
    return this;
  }

  @Step("Перейти ко входу по ссылке «Sign in»")
  public LandingPage goToSignIn() {
    signInLink.click();
    return new LandingPage(page);
  }
}
