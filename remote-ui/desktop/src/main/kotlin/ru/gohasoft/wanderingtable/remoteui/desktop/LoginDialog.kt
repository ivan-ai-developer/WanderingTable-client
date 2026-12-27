package ru.gohasoft.wanderingtable.remoteui.desktop

import java.awt.Dialog
import java.awt.GraphicsEnvironment
import java.awt.GridLayout
import java.awt.Window
import javax.swing.JComboBox
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JPasswordField
import javax.swing.JTextField
import javax.swing.SwingUtilities

// A hidden shared Swing owner can leave the prompt behind Studio without a taskbar entry.
private fun confirm(content: JPanel, action: String): Boolean {
    val pane = JOptionPane(content, JOptionPane.PLAIN_MESSAGE, JOptionPane.OK_CANCEL_OPTION,
        null, arrayOf(action, "Отмена"), action)
    val dialog = JDialog(null as Window?, "Публикация Remote UI", Dialog.ModalityType.APPLICATION_MODAL)
    try {
        dialog.contentPane = pane
        dialog.defaultCloseOperation = JDialog.DISPOSE_ON_CLOSE
        pane.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY) { dialog.dispose() }
        dialog.pack()
        dialog.setLocationRelativeTo(null)
        dialog.isAlwaysOnTop = true
        dialog.isVisible = true
        return pane.value == action
    } finally {
        dialog.dispose()
    }
}

/** Use the KSP registry, independent of the file currently focused in Android Studio. */
fun chooseSource(paths: List<String>): String {
    require(paths.isNotEmpty()) { "Нет файлов новостей с @NewsSource" }
    val labels = paths.map { path ->
        val name = path.substringAfterLast('/')
        if (paths.count { it.substringAfterLast('/') == name } == 1) name else path
    }.toTypedArray()
    var selected: String? = null
    SwingUtilities.invokeAndWait {
        val files = JComboBox(labels)
        val panel = JPanel(GridLayout(0, 1, 0, 4)).apply {
            add(JLabel("Файл новости").also { it.labelFor = files })
            add(files)
        }
        if (confirm(panel, "Выбрать")) selected = paths[files.selectedIndex]
    }
    return selected ?: throw PublicationFailure("Выбор новости отменён")
}

internal class LoginPanel(address: String, id: String) : JPanel(GridLayout(0, 1, 0, 4)) {
    val email = JTextField(32)
    val password = JPasswordField(32)

    init {
        add(JLabel("Сервер   $address"))
        add(JLabel("Документ   $id"))
        add(JLabel("Электронная почта").also { it.labelFor = email })
        add(email)
        add(JLabel("Пароль").also { it.labelFor = password })
        add(password)
    }

    fun read(show: (LoginPanel) -> Boolean): Credentials? = try {
        if (show(this)) Credentials(email.text, password.password) else null
    } finally {
        password.text = ""
    }
}

// Neither the Gradle daemon nor the IDE console receives the credentials.
fun prompt(address: String, id: String): Credentials {
    check(!GraphicsEnvironment.isHeadless()) { "Для входа нужен графический сеанс на компьютере автора" }
    var credentials: Credentials? = null
    SwingUtilities.invokeAndWait {
        credentials = LoginPanel(address, id).read { form -> confirm(form, "Войти и опубликовать") }
    }
    return credentials ?: throw PublicationFailure("Публикация отменена до входа")
}
