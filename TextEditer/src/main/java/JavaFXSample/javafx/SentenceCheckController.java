package JavaFXSample.javafx;

import java.io.File;
import java.io.IOException;
import java.util.List;

import dataClass.CharInfo;
import dataClass.ProjectInfo;
import dataClass.ProjectProperty;
import fileControler.builder.CssBuilder;
import fileControler.builder.HtmlBuilder;
import fileControler.load.CharCssInfoLoader;
import fileControler.load.FolderInfoLoader;
import fileControler.load.ItemFinder;
import fileControler.load.ProjectInfoLoader;
import fileControler.load.PropertiesLoader;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.web.WebView;
import pathControler.GetPath;

/**
* SentenceCheck画面のコントローラー
* @version 2021/01/05 1.0.0 新規作成
* @since 1.0.0
* @author wadamasaya
*/
public class SentenceCheckController {

  @FXML
  private Label pathLabel;
  @FXML
  private WebView webView;

  @FXML
  private void switchToEditFile() throws IOException {
    App.setRoot("editFile");
  }

  /**
   * 画面の初期化処理
   * @throws IOException
   * @version 2021/01/05 1.0.0 新規作成
   * @since 1.0.0
   * @author wadamasaya
   */
  public void initialize() throws IOException {
    pageOpener();
  }

  /**
   * ファイルを読込、テキストエリアに設定する
   * @throws IOException
   * @version 2021/01/05 1.0.0 新規作成
   * @since 1.0.0
   * @author wadamasaya
   */
  private void pageOpener() throws IOException {
    String[] targetProperties = PropertiesLoader.tmpPathDataLoader();

    // 編集対象のプロジェクトに設定されたキャラの色を取得
    ProjectInfo projectInfo = ItemFinder.projectOf(ProjectInfoLoader.projectInfoLoader(), targetProperties[0]);
    List<CharInfo> charInfoList = List.of();
    if (projectInfo != null) {
      ProjectProperty projectProperty = FolderInfoLoader.folderInfoLoader(projectInfo.getProjectInfoPath());
      charInfoList = CharCssInfoLoader.charCssInfoLoader(projectProperty.getAnimeTitle());
    }

    // 編集中の文章(保存前の変更を含む)を表示する
    HtmlBuilder.htmlBuilder(EditFileController.getDraft(), charInfoList);
    CssBuilder.cssBuilder(charInfoList);

    File htmlFile = new File(GetPath.getConfigPath() + "/SentenceCheck/tmp.html");
    webView.getEngine().load(htmlFile.toURI().toString());
    pathLabel.setText(targetProperties[1]);
  }
}