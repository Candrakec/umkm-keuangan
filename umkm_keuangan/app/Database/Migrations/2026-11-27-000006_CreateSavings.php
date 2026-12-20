<?php

namespace App\Database\Migrations;

use CodeIgniter\Database\Migration;

/** Catatan tabungan: setor (deposit) dan tarik (withdraw). */
class CreateSavings extends Migration
{
    public function up()
    {
        $this->forge->addField([
            'id'         => ['type' => 'INT', 'constraint' => 11, 'unsigned' => true, 'auto_increment' => true],
            'user_id'    => ['type' => 'INT', 'constraint' => 11, 'unsigned' => true],
            'type'       => ['type' => 'ENUM', 'constraint' => ['deposit', 'withdraw']],
            'title'      => ['type' => 'VARCHAR', 'constraint' => 150],
            'amount'     => ['type' => 'DECIMAL', 'constraint' => '15,2', 'default' => 0],
            'sv_date'    => ['type' => 'DATE'],
            'note'       => ['type' => 'TEXT', 'null' => true],
            'created_at' => ['type' => 'DATETIME', 'null' => true],
            'updated_at' => ['type' => 'DATETIME', 'null' => true],
        ]);
        $this->forge->addKey('id', true);
        $this->forge->addKey(['user_id', 'sv_date']);
        $this->forge->addForeignKey('user_id', 'users', 'id', 'CASCADE', 'CASCADE');
        $this->forge->createTable('savings');
    }

    public function down()
    {
        $this->forge->dropTable('savings', true);
    }
}
