/*
#    This program is free software: you can redistribute it and/or modify
#    it under the terms of the GNU General Public License as published by
#    the Free Software Foundation, either version 3 of the License, or
#    (at your option) any later version.
#
#    This program is distributed in the hope that it will be useful,
#    but WITHOUT ANY WARRANTY; without even the implied warranty of
#    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
#    GNU General Public License for more details.
#
#    You should have received a copy of the GNU General Public License
#    along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

/*
 * Authors:
 * Mateusz Sławomir Lach ( matlak, msl )
 */
package jchess;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Collects the three players' names for a local game. */
public class DrawLocalSettings extends JPanel
{
    private final JTextField[] names = new JTextField[3];

    DrawLocalSettings(JDialog parent)
    {
        super(new GridBagLayout());
        GridBagConstraints fields = new GridBagConstraints();
        fields.anchor = GridBagConstraints.WEST;
        fields.insets = new Insets(5, 6, 5, 6);
        for (int region = 0; region < names.length; region++)
        {
            String color = Moves.regionLabel(region);
            fields.gridy = region;
            fields.gridx = 0;
            JLabel label = new JLabel(color);
            add(label, fields);
            fields.gridx = 1;
            names[region] = new JTextField(color, 14);
            names[region].setName("localPlayer" + region);
            label.setLabelFor(names[region]);
            add(names[region], fields);
        }
        JButton start = new JButton("Start game");
        start.setName("startLocalGame");
        fields.gridy = names.length;
        fields.anchor = GridBagConstraints.EAST;
        add(start, fields);
        parent.getRootPane().setDefaultButton(start);
        start.addActionListener(event -> startGame(parent));
    }

    private void startGame(JDialog parent)
    {
        String[] playerNames = new String[names.length];
        for (int i = 0; i < names.length; i++)
        {
            playerNames[i] = names[i].getText().trim();
            if (playerNames[i].isEmpty())
            {
                JOptionPane.showMessageDialog(this, "Enter a name for each player.");
                names[i].requestFocusInWindow();
                return;
            }
        }
        Game game = new Game(BoardTopology.THREE_PLAYER, new Random());
        game.setLocalNames(playerNames);
        game.newGame();
        JChessApp.jcv.showLocalGame(game);
        parent.setVisible(false);
    }
}
